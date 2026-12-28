import 'package:flutter/material.dart';

String statusLabel(String s) {
  switch (s) {
    case 'CREATED':
      return 'Cr\u00e9\u00e9e';
    case 'PREPARED':
      return 'Pr\u00e9par\u00e9e';
    case 'LOADED':
      return 'Charg\u00e9e';
    case 'IN_TRANSIT':
      return 'En route';
    case 'AT_PORT_BORDER':
      return 'Port / fronti\u00e8re';
    case 'DELIVERED':
      return 'Livr\u00e9e';
    case 'INCIDENT':
      return 'Incident';
    default:
      return s;
  }
}

Color statusColor(String s) {
  switch (s) {
    case 'DELIVERED':
      return Colors.green.shade700;
    case 'INCIDENT':
      return Colors.red.shade700;
    case 'AT_PORT_BORDER':
      return Colors.orange.shade800;
    case 'IN_TRANSIT':
      return Colors.blue.shade700;
    default:
      return Colors.blueGrey.shade600;
  }
}

String delayCauseLabel(String? c) {
  switch (c) {
    case 'LOADING_WAIT':
      return 'Attente au chargement';
    case 'PORT_BORDER':
      return 'Port / fronti\u00e8re';
    case 'TRAFFIC':
      return 'Circulation';
    case 'BREAKDOWN':
      return 'Panne';
    case 'OTHER':
      return 'Autre';
    default:
      return 'Cause inconnue';
  }
}

String formatDateTime(DateTime? d) {
  if (d == null) return '-';
  String two(int n) => n.toString().padLeft(2, '0');
  return '${two(d.day)}/${two(d.month)} ${two(d.hour)}:${two(d.minute)}';
}