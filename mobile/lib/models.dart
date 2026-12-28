/// Mission (livraison) telle que renvoyee par GET /api/missions.
class Mission {
  const Mission({
    required this.shipmentId,
    required this.orderId,
    required this.vehicleId,
    required this.status,
    this.orderReference,
    this.customerName,
    this.customerCountry,
    this.deliveryWindow,
    this.quantityKg,
    this.dueAt,
    this.plannedEta,
    this.currentEta,
    this.delayMinutes = 0,
    this.delayCause,
    this.deliveredAt,
    this.allowedNextStatuses = const [],
  });

  final int shipmentId;
  final int orderId;
  final String? orderReference;
  final String? customerName;
  final String? customerCountry;
  final String? deliveryWindow;
  final double? quantityKg;
  final DateTime? dueAt;
  final String vehicleId;
  final String status;
  final DateTime? plannedEta;
  final DateTime? currentEta;
  final int delayMinutes;
  final String? delayCause;
  final DateTime? deliveredAt;
  final List<String> allowedNextStatuses;

  factory Mission.fromJson(Map<String, dynamic> j) {
    return Mission(
      shipmentId: (j['shipmentId'] as num).toInt(),
      orderId: (j['orderId'] as num).toInt(),
      orderReference: j['orderReference'] as String?,
      customerName: j['customerName'] as String?,
      customerCountry: j['customerCountry'] as String?,
      deliveryWindow: j['deliveryWindow'] as String?,
      quantityKg: (j['quantityKg'] as num?)?.toDouble(),
      dueAt: _date(j['dueAt']),
      vehicleId: j['vehicleId'] as String,
      status: j['status'] as String,
      plannedEta: _date(j['plannedEta']),
      currentEta: _date(j['currentEta']),
      delayMinutes: (j['delayMinutes'] as num?)?.toInt() ?? 0,
      delayCause: j['delayCause'] as String?,
      deliveredAt: _date(j['deliveredAt']),
      allowedNextStatuses: ((j['allowedNextStatuses'] as List<dynamic>?) ?? const [])
          .map((e) => e as String)
          .toList(),
    );
  }

  static DateTime? _date(Object? v) => v == null ? null : DateTime.parse(v as String).toLocal();
}