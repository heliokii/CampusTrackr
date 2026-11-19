// Display helpers, ported from the retired web app's format.js (git tag web-m2) as screens need them.

/// 1st, 2nd, 3rd, 4th, 11th, 12th, 13th, 21st, 111th.
String ordinal(int n) {
  final lastTwo = n % 100;
  final suffix = lastTwo >= 11 && lastTwo <= 13
      ? 'th'
      : switch (n % 10) {
          1 => 'st',
          2 => 'nd',
          3 => 'rd',
          _ => 'th',
        };
  return '$n$suffix';
}
