// Keyword search on the device, ported from the web app's findKeywordMatches.js and search.js (git tag web-m2).
// Same path for demo data, live data and (A9) the offline cache. Meaning-based search arrives in A8.
import 'items.dart';

/// A result and the query words it contains, as the user typed them (lowercased).
typedef Hit = ({Item item, List<String> matched});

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

List<String> _words(String text) {
  final plain = text.toLowerCase().split('').map((ch) => _accents[ch] ?? ch).join().replaceAll(_marks, '');
  return {...plain.split(_split)}.where((w) => w.isNotEmpty && !_stopwords.contains(w)).toList();
}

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

/// Browse: filter, then rank by the query (newest first when there is none, and among equal scores).
/// [lost] null means both kinds of report.
List<Hit> searchItems(List<Item> items, {String q = '', bool? lost, String? category, String? building, int? floor}) {
  final pool = [
    for (final it in items)
      if ((lost == null || it.lost == lost) &&
          (category == null || it.categoryId == category) &&
          (building == null || it.buildingId == building) &&
          (floor == null || it.floor == floor))
        it,
  ]..sort((a, b) => b.createdAt.compareTo(a.createdAt));
  if (q.trim().isEmpty) return [for (final item in pool) (item: item, matched: const <String>[])];
  return [for (final h in findKeywordMatches(q, pool)) (item: h.item, matched: h.matched)];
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
  return [for (final (_, h) in hits.take(3)) (item: h.item, matched: h.matched)];
}
