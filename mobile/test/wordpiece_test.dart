import 'dart:convert';
import 'dart:io';

import 'package:campustrackr/data/wordpiece.dart';
import 'package:flutter_test/flutter_test.dart';

// The fixture was made with Hugging Face's BertWordPieceTokenizer on the same vocab.txt
// (lowercase, strip accents, clean text, Chinese characters spaced), the tokenizer the model was trained with.
final _vocab = WordPiece.parse(File('assets/models/vocab.txt').readAsStringSync());
final _fixture = (jsonDecode(File('test/fixtures/wordpiece.json').readAsStringSync()) as List).cast<Map<String, dynamic>>();

void main() {
  for (final case_ in _fixture) {
    test('the same ids as Hugging Face for ${jsonEncode(case_['text'])}', () {
      expect(_vocab.encode(case_['text'] as String), (case_['ids'] as List).cast<int>());
    });
  }

  test('basic tokens: lowercase, accents gone, punctuation on its own', () {
    expect(basicTokens("Café, I'm 65W!"), ['cafe', ',', 'i', "'", 'm', '65w', '!']);
    expect(basicTokens('  \t\n '), isEmpty);
    expect(basicTokens('中文'), ['中', '文']);
  });

  test('long text is cut to the model length, ending with [SEP]', () {
    final ids = _vocab.encode(List.filled(400, 'bottle').join(' '));
    expect(ids, hasLength(256));
    expect(ids.first, 101);
    expect(ids.last, 102);
    expect(_vocab.encode(''), [101, 102]);
  });

  test('a word with no pieces is one [UNK]', () {
    expect(_vocab.encode('🧴'), [101, 100, 102]);
    expect(_vocab.encode('a' * 101), [101, 100, 102]); // longer than any word BERT cuts
  });
}
