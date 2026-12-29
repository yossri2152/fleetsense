import 'package:flutter/material.dart';

import '../api.dart';
import '../auth.dart';
import '../models.dart';
import '../status.dart';
import 'mission_detail_screen.dart';

class MissionsScreen extends StatefulWidget {
  const MissionsScreen({super.key, required this.api, required this.username, required this.onLogout});

  final MissionApi api;
  final String username;
  final VoidCallback onLogout;

  @override
  State<MissionsScreen> createState() => _MissionsScreenState();
}

class _MissionsScreenState extends State<MissionsScreen> {
  late Future<List<Mission>> _future;
  bool _includeDelivered = false;

  @override
  void initState() {
    super.initState();
    _future = _load();
  }

  Future<List<Mission>> _load() => widget.api.list(includeDelivered: _includeDelivered);

  void _reload() {
    setState(() {
      _future = _load();
    });
  }

  Future<void> _open(Mission m) async {
    await Navigator.of(context).push(
      MaterialPageRoute<void>(builder: (_) => MissionDetailScreen(api: widget.api, mission: m)),
    );
    if (mounted) _reload();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Text('Missions de ${widget.username}'),
        actions: [
          IconButton(
            tooltip: _includeDelivered ? 'Masquer les livraisons termin\u00e9es' : 'Afficher les livraisons termin\u00e9es',
            icon: Icon(_includeDelivered ? Icons.visibility : Icons.visibility_off),
            onPressed: () {
              _includeDelivered = !_includeDelivered;
              _reload();
            },
          ),
          IconButton(tooltip: 'Actualiser', icon: const Icon(Icons.refresh), onPressed: _reload),
          IconButton(tooltip: 'D\u00e9connexion', icon: const Icon(Icons.logout), onPressed: widget.onLogout),
        ],
      ),
      body: FutureBuilder<List<Mission>>(
        future: _future,
        builder: (context, snap) {
          if (snap.connectionState != ConnectionState.done) {
            return const Center(child: CircularProgressIndicator());
          }
          if (snap.hasError) {
            return _ErrorView(error: snap.error!, onRetry: _reload, onLogout: widget.onLogout);
          }
          final missions = snap.data ?? const <Mission>[];
          if (missions.isEmpty) {
            return const Center(child: Text('Aucune mission'));
          }
          return RefreshIndicator(
            onRefresh: () async {
              _reload();
              try {
                await _future;
              } catch (_) {}
            },
            child: ListView.builder(
              padding: const EdgeInsets.all(12),
              itemCount: missions.length,
              itemBuilder: (context, i) => _MissionTile(mission: missions[i], onTap: () => _open(missions[i])),
            ),
          );
        },
      ),
    );
  }
}

class _MissionTile extends StatelessWidget {
  const _MissionTile({required this.mission, required this.onTap});

  final Mission mission;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final m = mission;
    final color = statusColor(m.status);
    final eta = formatDateTime(m.currentEta ?? m.plannedEta);
    final delay = m.delayMinutes > 0 ? '\nRetard : ${m.delayMinutes} min' : '';
    return Card(
      child: ListTile(
        isThreeLine: true,
        onTap: onTap,
        title: Text(m.customerName ?? 'Client inconnu'),
        subtitle: Text('Commande ${m.orderReference ?? m.orderId} - ${m.vehicleId}\nETA $eta$delay'),
        trailing: Chip(
          label: Text(statusLabel(m.status), style: TextStyle(color: color)),
          backgroundColor: color.withValues(alpha: 0.12),
          side: BorderSide(color: color),
        ),
      ),
    );
  }
}

class _ErrorView extends StatelessWidget {
  const _ErrorView({required this.error, required this.onRetry, required this.onLogout});

  final Object error;
  final VoidCallback onRetry;
  final VoidCallback onLogout;

  @override
  Widget build(BuildContext context) {
    final e = error;
    final expired = (e is ApiException && e.status == 401) || e is AuthException;
    final text = e is ApiException ? e.message : (e is AuthException ? e.message : 'Serveur injoignable');
    return Center(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Text(text),
          const SizedBox(height: 12),
          FilledButton(
            onPressed: expired ? onLogout : onRetry,
            child: Text(expired ? 'Se reconnecter' : 'R\u00e9essayer'),
          ),
        ],
      ),
    );
  }
}