// Display helpers, ported from the retired web app's format.js (git tag web-m2) as screens need them.
// All times are shown in Asia/Manila.
import 'places.dart';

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

const _months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

/// Manila has no daylight saving time, so UTC+8 all year; this keeps the intl package out.
DateTime toManila(DateTime t) => t.toUtc().add(const Duration(hours: 8));

/// "Nov 20, 3:42 PM" in Manila time.
String formatWhen(DateTime t) => '${formatDay(t)}, ${formatTime(t)}';

/// "Nov 20" in Manila time.
String formatDay(DateTime t) {
  final m = toManila(t);
  return '${_months[m.month - 1]} ${m.day}';
}

/// "3:42 PM" in Manila time.
String formatTime(DateTime t) {
  final m = toManila(t);
  final hour = m.hour % 12 == 0 ? 12 : m.hour % 12;
  return '$hour:${m.minute.toString().padLeft(2, '0')} ${m.hour < 12 ? 'AM' : 'PM'}';
}

const _steps = [(60.0, 'second'), (60.0, 'minute'), (24.0, 'hour'), (7.0, 'day'), (4.35, 'week'), (12.0, 'month')];

/// "2 hours ago", "yesterday", "last week": the web's Intl.RelativeTimeFormat with numeric: 'auto'.
String relativeTime(DateTime t, {DateTime? now}) {
  var value = t.difference(now ?? DateTime.now()).inMilliseconds / 1000;
  var unit = 'year';
  for (final (size, name) in _steps) {
    if (value.abs() < size) {
      unit = name;
      break;
    }
    value /= size;
  }
  final n = value.round();
  if (n == 0) return 'now';
  if (n.abs() == 1 && unit == 'day') return n < 0 ? 'yesterday' : 'tomorrow';
  if (n.abs() == 1 && unit != 'second' && unit != 'minute' && unit != 'hour') return '${n < 0 ? 'last' : 'next'} $unit';
  final count = '${n.abs()} $unit${n.abs() == 1 ? '' : 's'}';
  return n < 0 ? '$count ago' : 'in $count';
}

/// "CICS · 3F" for cards and tickets.
String placeShort(Building? b, int floor) =>
    [if (b != null) b.abbr.isEmpty ? b.name : b.abbr, '${floor}F'].join(' · ');

/// "CICS Building, 3rd floor" for sentences and screen readers; one-floor buildings drop the floor.
String placeLong(Building? b, int floor) => [b?.name ?? 'Unknown building', if ((b?.levels ?? 2) > 1) '${ordinal(floor)} floor'].join(', ');
