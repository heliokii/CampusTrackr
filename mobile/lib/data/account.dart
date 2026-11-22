// The signed-in person's own account: name, email, photo and activity. Nobody else ever sees any of it
// (profiles are read-own; the avatars bucket is private to its owner, 0006_account.sql).
import 'dart:typed_data';

import 'package:material_ui/material_ui.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

import 'claims.dart';
import 'desk.dart';
import 'items.dart';
import 'offline.dart';
import 'supabase.dart';

/// [staff]: desk staff or an admin, who also get the security desk.
typedef Account = ({String name, String email, String? avatarPath, int reports, int returned, int claims, bool staff});

/// "AR" for "Ana Reyes", "A" for "Ana"; empty when there is no name.
String initials(String name) =>
    name.trim().split(RegExp(r'\s+')).where((w) => w.isNotEmpty).take(2).map((w) => w.characters.first.toUpperCase()).join();

/// Items that went home through this person: their reports marked returned, and the items they got back.
int returnedCount(Dashboard d) =>
    d.reports.where((r) => r.status == ItemStatus.resolved).length +
    d.mine.where((c) => c.status == ClaimStatus.approved && c.item?.status == ItemStatus.resolved).length;

/// The profile and the stats; the stats come from the same lists as the Claims tab.
Future<Account> loadAccount() async {
  final user = supabase.auth.currentUser!;
  final (row, dashboard, staff) = await (
    supabase.from('profiles').select('full_name, avatar_path').eq('id', user.id).single(),
    loadDashboard(),
    isStaff(),
  ).wait;
  return (
    name: row['full_name'] as String? ?? '',
    email: user.email ?? '',
    avatarPath: row['avatar_path'] as String?,
    reports: dashboard.reports.length,
    returned: returnedCount(dashboard),
    claims: dashboard.mine.length,
    staff: staff,
  );
}

/// Replaces the profile photo at `avatars/<user id>/avatar.webp`. Returns its path.
Future<String> uploadAvatar(Uint8List webp) async {
  final me = supabase.auth.currentUser!.id;
  final path = '$me/avatar.webp';
  await supabase.storage.from('avatars').uploadBinary(path, webp, fileOptions: const FileOptions(contentType: 'image/webp', upsert: true));
  await supabase.from('profiles').update({'avatar_path': path}).eq('id', me);
  return path;
}

/// A link to the photo that works for an hour (the bucket is private).
Future<String> avatarUrl(String path) => supabase.storage.from('avatars').createSignedUrl(path, 3600);

/// Deletes the account and everything in it (the delete-account Edge Function, A11), then the reports still waiting
/// on this phone. The caller signs out afterwards.
Future<void> deleteAccount() async {
  final me = supabase.auth.currentUser!.id;
  await supabase.functions.invoke('delete-account');
  try {
    final store = await localStore();
    for (final r in await store.queued(me)) {
      await store.remove(r.row['id'] as String);
    }
  } catch (e) {
    debugPrint('queued reports not cleared: $e'); // they only ever send as this account, which is gone
  }
}

/// Desk and admin accounts are removed by the campus admin; the function says so with a 409.
bool deskAccountRefused(Object error) => error is FunctionException && error.status == 409;
