import 'package:flutter/material.dart';

import '../api.dart';
import '../auth.dart';
import '../models.dart';
import '../status.dart';

class MissionDetailScreen extends StatefulWidget {
  const MissionDetailScreen({super.key, required this.api, required this.mission});

  final MissionApi api;
  final Mission mission;

  @override
  State<MissionDetailScreen> createState() => _MissionDetailScreenState();
}

class _MissionDetailScreenState extends State<MissionDetailScreen> {
  late Mission _mission = widget.mission;
  bool _busy = false;

  void _snack(String text) {
    ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(text)));
  }

  Future<void> _change(String next) async {
    final ok = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Confirmer'),
        content: Text('Passer la mission au statut "${statusLabel(next)}" ?'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Annuler')),
          FilledButton(onPressed: () => Navigator.pop(ctx, true), child: const Text('Confirmer')),
        ],
      ),
    );
    if (ok != true) return;
    setState(() => _busy = true);
    try {
      final updated = await widget.api.updateStatus(_mission.shipmentId, next);
      if (!mounted) return;
      setState(() => _mission = updated);
    } on ApiException catch (e) {
      if (mounted) _snack(e.message);
    } on AuthException catch (e) {
      if (mounted) _snack(e.message);
    } catch (_) {
      if (mounted) _snack('Serveur injoignable');
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final m = _mission;
    final color = statusColor(m.status);
    return Scaffold(
      appBar: AppBar(title: Text('Mission #${m.shipmentId}')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Row(
            children: [
              Chip(
                label: Text(statusLabel(m.status), style: TextStyle(color: color)),
                backgroundColor: color.withValues(alpha: 0.12),
                side: BorderSide(color: color),
              ),
            ],
          ),
          const SizedBox(height: 8),
          _InfoRow('Client', m.customerName ?? '-'),
          _InfoRow('Pays', m.customerCountry ?? '-'),
          _InfoRow('Commande', m.orderReference ?? '${m.orderId}'),
          _InfoRow('Quantit\u00e9', m.quantityKg == null ? '-' : '${m.quantityKg!.toStringAsFixed(0)} kg'),
          _InfoRow('V\u00e9hicule', m.vehicleId),
          _InfoRow('Fen\u00eatre de livraison', m.deliveryWindow ?? '-'),
          _InfoRow('\u00c9ch\u00e9ance', formatDateTime(m.dueAt)),
          _InfoRow('ETA pr\u00e9vue', formatDateTime(m.plannedEta)),
          _InfoRow('ETA actuelle', formatDateTime(m.currentEta)),
          _InfoRow('Retard', m.delayMinutes > 0 ? '${m.delayMinutes} min (${delayCauseLabel(m.delayCause)})' : 'Aucun'),
          if (m.deliveredAt != null) _InfoRow('Livr\u00e9e le', formatDateTime(m.deliveredAt)),
          const SizedBox(height: 24),
          if (m.allowedNextStatuses.isEmpty)
            const Text('Aucune action disponible pour cette mission.')
          else
            Wrap(
              spacing: 12,
              runSpacing: 12,
              children: [
                for (final next in m.allowedNextStatuses)
                  FilledButton(
                    style: FilledButton.styleFrom(backgroundColor: statusColor(next)),
                    onPressed: _busy ? null : () => _change(next),
                    child: Text(statusLabel(next)),
                  ),
              ],
            ),
        ],
      ),
    );
  }
}

class _InfoRow extends StatelessWidget {
  const _InfoRow(this.label, this.value);

  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 6),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          SizedBox(width: 170, child: Text(label, style: Theme.of(context).textTheme.labelLarge)),
          Expanded(child: Text(value)),
        ],
      ),
    );
  }
}