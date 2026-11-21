// BERT's WordPiece tokenizer for all-MiniLM-L6-v2 (uncased), in Dart. It gives the ids Hugging Face's
// BertWordPieceTokenizer gives (lowercase, accents stripped), checked in test/wordpiece_test.dart against a fixture
// made with it. The model only understands these ids, so they have to match exactly.
import 'dart:convert';

class WordPiece {
  WordPiece(List<String> vocab) : _ids = {for (final (i, token) in vocab.indexed) token: i} {
    _cls = _ids['[CLS]']!;
    _sep = _ids['[SEP]']!;
    _unk = _ids['[UNK]']!;
  }

  /// From vocab.txt: one token per line, the line number is its id.
  factory WordPiece.parse(String vocabTxt) => WordPiece(const LineSplitter().convert(vocabTxt));

  final Map<String, int> _ids;
  late final int _cls, _sep, _unk;

  /// `[CLS]`, the word pieces, `[SEP]`, cut to [maxLength] ids (the model was trained on 256).
  List<int> encode(String text, {int maxLength = 256}) {
    final ids = <int>[_cls];
    for (final word in basicTokens(text)) {
      ids.addAll(_pieces(word));
      if (ids.length >= maxLength - 1) break;
    }
    return [...ids.take(maxLength - 1), _sep];
  }

  // Greedy longest match first; pieces after the first carry "##". A word that can't be cut is one [UNK].
  List<int> _pieces(String word) {
    final chars = word.runes.toList();
    if (chars.length > 100) return [_unk];
    final out = <int>[];
    var start = 0;
    while (start < chars.length) {
      int? id;
      var end = chars.length;
      for (; end > start; end--) {
        final piece = String.fromCharCodes(chars, start, end);
        id = _ids[start == 0 ? piece : '##$piece'];
        if (id != null) break;
      }
      if (id == null) return [_unk];
      out.add(id);
      start = end;
    }
    return out;
  }
}

/// BERT's basic tokenization: drop control characters, space out Chinese characters, lowercase, strip accents,
/// then split on whitespace and around every punctuation mark.
List<String> basicTokens(String text) {
  final clean = StringBuffer();
  for (final r in text.runes) {
    if (r == 0 || r == 0xFFFD || _isControl(r)) continue;
    if (_isWhitespace(r)) {
      clean.write(' ');
    } else if (_isCjk(r)) {
      clean
        ..write(' ')
        ..writeCharCode(r)
        ..write(' ');
    } else {
      clean.writeCharCode(r);
    }
  }
  final out = <String>[];
  for (final raw in clean.toString().split(' ')) {
    if (raw.isEmpty) continue;
    var word = StringBuffer();
    for (final r in _stripAccents(raw.toLowerCase()).runes) {
      if (_isPunctuation(r)) {
        if (word.isNotEmpty) out.add(word.toString());
        word = StringBuffer();
        out.add(String.fromCharCode(r));
      } else {
        word.writeCharCode(r);
      }
    }
    if (word.isNotEmpty) out.add(word.toString());
  }
  return out;
}

// Dart has no NFD, so the accented Latin letters people type are folded by table and combining marks dropped.
// shortcut: Latin-1 and Latin Extended-A only; extend the table if other scripts' accents show up in reports
const _accents = {
  'à': 'a', 'á': 'a', 'â': 'a', 'ã': 'a', 'ä': 'a', 'å': 'a', 'ā': 'a', 'ă': 'a', 'ą': 'a', 'ç': 'c', 'ć': 'c', //
  'ĉ': 'c', 'ċ': 'c', 'č': 'c', 'ď': 'd', 'è': 'e', 'é': 'e', 'ê': 'e', 'ë': 'e', 'ē': 'e', 'ĕ': 'e', 'ė': 'e', //
  'ę': 'e', 'ě': 'e', 'ĝ': 'g', 'ğ': 'g', 'ġ': 'g', 'ģ': 'g', 'ĥ': 'h', 'ì': 'i', 'í': 'i', 'î': 'i', 'ï': 'i', //
  'ĩ': 'i', 'ī': 'i', 'ĭ': 'i', 'į': 'i', 'ĵ': 'j', 'ķ': 'k', 'ĺ': 'l', 'ļ': 'l', 'ľ': 'l', 'ñ': 'n', 'ń': 'n', //
  'ņ': 'n', 'ň': 'n', 'ò': 'o', 'ó': 'o', 'ô': 'o', 'õ': 'o', 'ö': 'o', 'ō': 'o', 'ŏ': 'o', 'ő': 'o', 'ŕ': 'r', //
  'ŗ': 'r', 'ř': 'r', 'ś': 's', 'ŝ': 's', 'ş': 's', 'š': 's', 'ţ': 't', 'ť': 't', 'ù': 'u', 'ú': 'u', 'û': 'u', //
  'ü': 'u', 'ũ': 'u', 'ū': 'u', 'ŭ': 'u', 'ů': 'u', 'ű': 'u', 'ų': 'u', 'ŵ': 'w', 'ý': 'y', 'ÿ': 'y', 'ŷ': 'y', //
  'ź': 'z', 'ż': 'z', 'ž': 'z',
};

String _stripAccents(String word) {
  final out = StringBuffer();
  for (final r in word.runes) {
    if (r >= 0x300 && r <= 0x36F) continue; // a combining mark on its own
    final ch = String.fromCharCode(r);
    out.write(_accents[ch] ?? ch);
  }
  return out.toString();
}

bool _isWhitespace(int r) =>
    r == 0x20 || r == 0x09 || r == 0x0A || r == 0x0D || r == 0xA0 || r == 0x1680 || (r >= 0x2000 && r <= 0x200A) ||
    r == 0x202F || r == 0x205F || r == 0x3000;

// Unicode Cc and Cf, except the tab and newlines (which are whitespace)
bool _isControl(int r) =>
    (r < 0x20 && r != 0x09 && r != 0x0A && r != 0x0D) || (r >= 0x7F && r <= 0x9F) || r == 0xAD ||
    (r >= 0x200B && r <= 0x200F) || (r >= 0x202A && r <= 0x202E) || (r >= 0x2060 && r <= 0x2064) || r == 0xFEFF;

// ASCII symbols count as punctuation in BERT; beyond ASCII, the Unicode punctuation blocks people actually type
bool _isPunctuation(int r) =>
    (r >= 33 && r <= 47) || (r >= 58 && r <= 64) || (r >= 91 && r <= 96) || (r >= 123 && r <= 126) ||
    const {0xA1, 0xA7, 0xAB, 0xB6, 0xB7, 0xBB, 0xBF}.contains(r) || (r >= 0x2010 && r <= 0x2027) ||
    (r >= 0x2030 && r <= 0x205E) || (r >= 0x3001 && r <= 0x3003) || (r >= 0x3008 && r <= 0x3011) ||
    (r >= 0x3014 && r <= 0x301F) || (r >= 0xFF01 && r <= 0xFF0F) || (r >= 0xFF1A && r <= 0xFF20);

bool _isCjk(int r) =>
    (r >= 0x4E00 && r <= 0x9FFF) || (r >= 0x3400 && r <= 0x4DBF) || (r >= 0x20000 && r <= 0x2A6DF) ||
    (r >= 0x2A700 && r <= 0x2CEAF) || (r >= 0xF900 && r <= 0xFAFF) || (r >= 0x2F800 && r <= 0x2FA1F);
