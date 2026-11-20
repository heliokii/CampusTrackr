// Made-up sample reports for demo mode, from the web app's demo-data.js (git tag web-m2).
// Never shown when Supabase is connected; screens show a DEMO DATA stamp beside them.
import 'items.dart';

Item _sample(
  String id,
  String type,
  String name,
  String categoryId,
  String buildingId,
  int floor,
  int hoursAgo,
  String description, [
  ItemStatus status = ItemStatus.active,
]) {
  final now = DateTime.now().toUtc();
  return Item(
    id: 'sample-$id',
    lost: type == 'lost',
    name: name,
    categoryId: categoryId,
    buildingId: buildingId,
    floor: floor,
    description: description,
    status: status,
    happenedAt: now.subtract(Duration(hours: hoursAgo + 1)),
    createdAt: now.subtract(Duration(hours: hoursAgo)),
  );
}

/// Built once, the first time demo mode reads it, with times relative to that moment.
final demoItems = [
  _sample('01', 'found', 'Vacuum tumbler, black', 'bottles', 'ceafa', 1, 2,
      'Matte black 500 ml tumbler with a small dent near the base. Left on a bench in the lobby.'),
  _sample('02', 'found', 'Blue lunch box with stickers', 'bottles', 'cics', 3, 5, 'Two-layer blue lunch box. Covered in cartoon stickers.'),
  _sample('03', 'found', 'Student ID in a green lanyard', 'ids-cards', 'ssc', 1, 7,
      'Found near the cashier windows. The name on the card is not shown in this report.'),
  _sample('04', 'lost', 'Scientific calculator', 'school-supplies', 'rgr', 2, 9,
      'Gray scientific calculator with a scratched sliding cover. Last used in a 2nd floor classroom.'),
  _sample('05', 'found', 'Wireless earbuds, white case', 'electronics', 'gym', 1, 12,
      'White charging case, no earbuds missing. Found on the bleachers after PE class.', ItemStatus.pendingClaim),
  _sample('06', 'found', 'Black umbrella with wooden handle', 'accessories', 'cics', 1, 20,
      'Folding umbrella, wooden hook handle. Left in the umbrella stand by the entrance.'),
  _sample('07', 'lost', 'Laptop charger, USB-C', 'electronics', 'cics', 4, 26, 'White 65 W USB-C charger with a frayed cable near the plug.'),
  _sample('08', 'found', 'Keys on an orange tag keychain', 'keys', 'ceafa', 3, 30, 'Three keys on a ring with a small orange tag keychain.'),
  _sample('09', 'lost', 'Engineering notebook, yellow cover', 'books-notes', 'ceafa', 2, 40,
      'Yellow spiral notebook with circuit diagrams. Name written inside the cover.'),
  _sample('10', 'lost', 'Green water bottle', 'bottles', 'bldg-01', 2, 52, 'Green insulated bottle with a carry loop and a university sticker.'),
  _sample('11', 'found', 'Eyeglasses in a brown case', 'accessories', 'ssc', 2, 60,
      'Black frames in a brown hard case. Found near the registrar windows.'),
  _sample('12', 'lost', 'Black backpack', 'bags', 'gym', 1, 75, 'Black backpack with a gray side pocket and a broken zipper pull.'),
  _sample('13', 'found', 'Brown leather wallet', 'wallets', 'rgr', 1, 90,
      'Brown bifold wallet. Handed to the guard desk; cards inside are kept private.'),
];
