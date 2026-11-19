import 'package:campustrackr/data/format.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('ordinal handles teens and hundreds', () {
    expect(
      [1, 2, 3, 4, 11, 12, 13, 21, 22, 23, 101, 111, 112, 113].map(ordinal),
      ['1st', '2nd', '3rd', '4th', '11th', '12th', '13th', '21st', '22nd', '23rd', '101st', '111th', '112th', '113th'],
    );
  });
}
