// Search on the device, ported from the web app's findKeywordMatches.js and search.js (git tag web-m2), with
// meaning added in A8 (vectors from semantic.dart). Same path for demo data, live data and (A9) the offline cache.
import 'dart:math' as math;
import 'dart:typed_data';

import 'items.dart';
import 'places.dart';

/// Why a result matched: words it shares with the query, a meaning close to it, or the building the query names.
enum MatchKind { none, words, meaning, building }

/// A result, the query words it contains (as the user typed them, lowercased), and why it matched.
typedef Hit = ({Item item, List<String> matched, MatchKind kind});

const _stopwords = {
  'a', 'an', 'and', 'are', 'at', 'be', 'by', 'for', 'from', 'has', 'have', 'i', 'in', 'is', 'it', 'its', 'my', //
  'near', 'of', 'on', 'or', 'our', 'the', 'this', 'that', 'to', 'was', 'were', 'with', 'lost', 'found', 'left', //
  'forgot', 'forgotten', 'someone', 'somewhere', 'yesterday', 'today', 'please', 'help', 'item', 'thing', //
  'color', 'colour',
};

// Dart has no NFKD, so precomposed Latin letters are folded by table and stray combining marks are dropped.
const _accents = {
  'à': 'a', 'á': 'a', 'â': 'a', 'ã': 'a', 'ä': 'a', 'å': 'a', 'ç': 'c', 'è': 'e', 'é': 'e', 'ê': 'e', 'ë': 'e', //
  'ì': 'i', 'í': 'i', 'î': 'i', 'ï': 'i', 'ñ': 'n', 'ò': 'o', 'ó': 'o', 'ô': 'o', 'õ': 'o', 'ö': 'o', 'ù': 'u', //
  'ú': 'u', 'û': 'u', 'ü': 'u', 'ý': 'y', 'ÿ': 'y',
};
final _marks = RegExp('[̀-ͯ]');
final _split = RegExp('[^a-z0-9]+');

// every word, repeats kept (BM25 counts them)
List<String> _plain(String text) {
  final plain = text.toLowerCase().split('').map((ch) => _accents[ch] ?? ch).join().replaceAll(_marks, '');
  return plain.split(_split).where((w) => w.isNotEmpty && !_stopwords.contains(w)).toList();
}

List<String> _words(String text) => {..._plain(text)}.toList();

// shortcut: English plurals only (glasses, batteries, boxes, keys); add a real stemmer if Filipino search lands
String _fold(String w) {
  if (w.length < 4) return w;
  if (RegExp(r'(ss|x|ch|sh)es$').hasMatch(w)) return w.substring(0, w.length - 2);
  if (RegExp(r'[^aeiou]ies$').hasMatch(w)) return '${w.substring(0, w.length - 3)}y';
  if (RegExp(r'[^su]s$').hasMatch(w) && !w.endsWith('is')) return w.substring(0, w.length - 1);
  return w;
}

/// Folded words, for matching only ("keys" and "key" meet; "cics" becomes "cic" on both sides).
List<String> tokenize(String text) => {..._words(text).map(_fold)}.toList();

/// Which query words appear in the text, as the user typed them (lowercased).
List<String> matchWords(String query, String text) {
  final have = tokenize(text).toSet();
  return _words(query).where((w) => have.contains(_fold(w))).toList();
}

String _textOf(Item it) => '${it.name} ${it.description}';

/// Items with at least one matching word, best first; ties keep the order they came in.
/// Score is the share of query words found.
List<({Item item, List<String> matched, double score})> findKeywordMatches(String query, List<Item> items) {
  final wanted = tokenize(query);
  if (wanted.isEmpty) return const [];
  final hits = [
    for (final (i, item) in items.indexed)
      if (matchWords(query, _textOf(item)) case final matched when matched.isNotEmpty)
        (i: i, item: item, matched: matched, score: matched.length / wanted.length),
  ];
  // Dart's sort isn't stable, so the index breaks ties
  hits.sort((a, b) => a.score != b.score ? b.score.compareTo(a.score) : a.i.compareTo(b.i));
  return [for (final h in hits) (item: h.item, matched: h.matched, score: h.score)];
}

/// Keyword ranking, Okapi BM25 (k1 1.2, b 0.75) over each report's folded words: a rare shared word counts for
/// more than a common one, and a long description doesn't win by length alone. Only reports sharing a word.
List<String> rankByWords(String query, List<Item> items) {
  final wanted = tokenize(query);
  if (wanted.isEmpty || items.isEmpty) return const [];
  final docs = [for (final it in items) [for (final w in _plain(_textOf(it))) _fold(w)]];
  final average = docs.fold<int>(0, (n, d) => n + d.length) / docs.length;
  final withWord = {for (final w in wanted) w: docs.where((d) => d.contains(w)).length};
  final scored = <({int i, double score})>[];
  for (final (i, doc) in docs.indexed) {
    var score = 0.0;
    for (final w in wanted) {
      final tf = doc.where((x) => x == w).length;
      if (tf == 0) continue;
      final n = withWord[w]!;
      final idf = math.log(1 + (docs.length - n + .5) / (n + .5));
      score += idf * tf * 2.2 / (tf + 1.2 * (.25 + .75 * doc.length / math.max(average, 1)));
    }
    if (score > 0) scored.add((i: i, score: score));
  }
  scored.sort((a, b) => a.score != b.score ? b.score.compareTo(a.score) : a.i.compareTo(b.i));
  return [for (final h in scored) items[h.i].id];
}

/// How close a report must be to the query to count as the same meaning: cosine of normalized vectors, tuned on
/// the demo reports with the int8 model ("water bottle" to the vacuum tumbler is 0.36, to a backpack 0.26).
// shortcut: one threshold for every query, tuned on 13 sample reports; retune on the pilot's real reports
const meaningThreshold = .28;

/// Cosine similarity of two vectors already scaled to length 1.
double cosine(Float32List a, Float32List b) {
  var s = 0.0;
  for (var i = 0; i < a.length; i++) {
    s += a[i] * b[i];
  }
  return s;
}

/// Reports from the closest to [query] in meaning, those at [meaningThreshold] or above.
List<String> rankByMeaning(Float32List query, Map<String, Float32List> vectors, Iterable<String> ids) {
  final scored = [
    for (final id in ids)
      if (vectors[id] case final v?)
        if (cosine(query, v) case final s when s >= meaningThreshold) (id: id, s: s),
  ]..sort((a, b) => b.s.compareTo(a.s));
  return [for (final h in scored) h.id];
}

/// Buildings the query names, by abbreviation ("cics", "gym") or full name ("student service center").
/// Unnamed buildings ("Building 07") never match, so "building" alone names nothing.
Set<String> buildingsNamed(String query) {
  final words = _words(query);
  final spaced = ' ${words.join(' ')} ';
  return {
    for (final b in buildings)
      if ((b.abbr.isNotEmpty && words.contains(b.abbr.toLowerCase())) || (b.named && spaced.contains(' ${_words(b.name).join(' ')} '))) b.id,
  };
}

/// Reciprocal rank fusion: each ranking adds 1 / (k + rank) to its ids (k = 60, as in the paper), so a report
/// near the top of any ranking rises, and one that several rankings agree on rises most.
Map<String, double> rrf(List<List<String>> rankings, {int k = 60}) {
  final out = <String, double>{};
  for (final ranking in rankings) {
    for (final (rank, id) in ranking.indexed) {
      out[id] = (out[id] ?? 0) + 1 / (k + rank + 1);
    }
  }
  return out;
}

/// Browse: filter, then rank by the query (newest first when there is none, and among equal scores).
/// Words (BM25), meaning ([meaning] is the query's vector and [vectors] the reports', once the model has read
/// them) and a building the query names are three rankings fused with RRF. Without vectors, words and
/// buildings alone. Each result says why it matched, shared words first. [lost] null means both kinds.
List<Hit> searchItems(
  List<Item> items, {
  String q = '',
  bool? lost,
  String? category,
  String? building,
  int? floor,
  Float32List? meaning,
  Map<String, Float32List> vectors = const {},
}) {
  final pool = [
    for (final it in items)
      if ((lost == null || it.lost == lost) &&
          (category == null || it.categoryId == category) &&
          (building == null || it.buildingId == building) &&
          (floor == null || it.floor == floor))
        it,
  ]..sort((a, b) => b.createdAt.compareTo(a.createdAt));
  if (q.trim().isEmpty) return [for (final item in pool) (item: item, matched: const <String>[], kind: MatchKind.none)];
  final byMeaning = meaning == null ? const <String>[] : rankByMeaning(meaning, vectors, [for (final it in pool) it.id]);
  final named = buildingsNamed(q);
  final byPlace = [for (final it in pool) if (named.contains(it.buildingId)) it.id];
  final fused = rrf([rankByWords(q, pool), byMeaning, byPlace]);
  final order = {for (final (i, it) in pool.indexed) it.id: i};
  final ids = fused.keys.toList()
    ..sort((a, b) => fused[a] != fused[b] ? fused[b]!.compareTo(fused[a]!) : order[a]!.compareTo(order[b]!));
  final byId = {for (final it in pool) it.id: it};
  final meant = byMeaning.toSet();
  return [
    for (final id in ids)
      if (matchWords(q, _textOf(byId[id]!)) case final matched)
        (
          item: byId[id]!,
          matched: matched,
          kind: matched.isNotEmpty ? MatchKind.words : (meant.contains(id) ? MatchKind.meaning : MatchKind.building),
        ),
  ];
}

/// The other side of a report: open reports of the opposite kind that share words with it,
/// same category first, at most 3.
List<Hit> possibleMatches(Item item, List<Item> pool) {
  final others = [
    for (final o in pool)
      if (o.id != item.id && o.lost != item.lost && o.open) o,
  ];
  final hits = findKeywordMatches(_textOf(item), others).indexed.toList()
    ..sort((a, b) {
      final same = (b.$2.item.categoryId == item.categoryId ? 1 : 0) - (a.$2.item.categoryId == item.categoryId ? 1 : 0);
      return same != 0 ? same : a.$1.compareTo(b.$1);
    });
  return [for (final (_, h) in hits.take(3)) (item: h.item, matched: h.matched, kind: MatchKind.words)];
}
