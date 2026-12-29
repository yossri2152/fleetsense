import 'package:flutter_test/flutter_test.dart';
import 'package:fleetsense_driver/models.dart';
import 'package:fleetsense_driver/status.dart';

void main() {
  test('Mission.fromJson lit la reponse de GET /api/missions', () {
    final m = Mission.fromJson({
      'shipmentId': 2,
      'orderId': 2,
      'orderReference': 'CMD-002',
      'customerName': 'Client test',
      'customerCountry': 'FR',
      'deliveryWindow': '06:00-10:00',
      'quantityKg': 1200.5,
      'dueAt': '2026-12-03T14:57:45.614723Z',
      'vehicleId': 'TN-4521',
      'status': 'IN_TRANSIT',
      'plannedEta': '2026-12-03T14:57:45.614723Z',
      'currentEta': null,
      'delayMinutes': 15,
      'delayCause': 'TRAFFIC',
      'deliveredAt': null,
      'allowedNextStatuses': ['AT_PORT_BORDER', 'DELIVERED', 'INCIDENT'],
    });
    expect(m.shipmentId, 2);
    expect(m.vehicleId, 'TN-4521');
    expect(m.quantityKg, 1200.5);
    expect(m.currentEta, isNull);
    expect(m.plannedEta, isNotNull);
    expect(m.delayMinutes, 15);
    expect(m.allowedNextStatuses, ['AT_PORT_BORDER', 'DELIVERED', 'INCIDENT']);
  });

  test('statusLabel et formatDateTime', () {
    expect(statusLabel('IN_TRANSIT'), 'En route');
    expect(statusLabel('INCONNU'), 'INCONNU');
    expect(formatDateTime(null), '-');
    expect(formatDateTime(DateTime(2026, 12, 3, 9, 5)), '03/12 09:05');
  });
}