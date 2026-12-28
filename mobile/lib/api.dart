import 'dart:convert';

import 'package:http/http.dart' as http;

import 'auth.dart';
import 'config.dart';
import 'models.dart';

class ApiException implements Exception {
  ApiException(this.status, this.message);
  final int status;
  final String message;

  @override
  String toString() => message;
}

/// Appels a l'API missions via le gateway.
class MissionApi {
  MissionApi(this._auth, {http.Client? client}) : _client = client ?? http.Client();

  final AuthService _auth;
  final http.Client _client;

  Future<Map<String, String>> _headers() async => {
        'Authorization': 'Bearer ${await _auth.token()}',
        'Content-Type': 'application/json',
      };

  Future<List<Mission>> list({bool includeDelivered = false}) async {
    final response = await _client.get(
      Uri.parse('${AppConfig.apiBase}/api/missions?includeDelivered=$includeDelivered'),
      headers: await _headers(),
    );
    _check(response);
    final data = jsonDecode(utf8.decode(response.bodyBytes)) as List<dynamic>;
    return data.map((e) => Mission.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<Mission> get(int id) async {
    final response = await _client.get(
      Uri.parse('${AppConfig.apiBase}/api/missions/$id'),
      headers: await _headers(),
    );
    _check(response);
    return Mission.fromJson(jsonDecode(utf8.decode(response.bodyBytes)) as Map<String, dynamic>);
  }

  Future<Mission> updateStatus(int id, String status) async {
    final response = await _client.patch(
      Uri.parse('${AppConfig.apiBase}/api/missions/$id/status'),
      headers: await _headers(),
      body: jsonEncode({'status': status}),
    );
    _check(response);
    return Mission.fromJson(jsonDecode(utf8.decode(response.bodyBytes)) as Map<String, dynamic>);
  }

  void _check(http.Response r) {
    if (r.statusCode >= 200 && r.statusCode < 300) return;
    switch (r.statusCode) {
      case 401:
        throw ApiException(401, 'Session expir\u00e9e');
      case 403:
        throw ApiException(403, 'Acc\u00e8s refus\u00e9');
      case 404:
        throw ApiException(404, 'Mission introuvable');
      case 409:
        throw ApiException(409, 'Changement de statut interdit');
      default:
        throw ApiException(r.statusCode, 'Erreur serveur (code ${r.statusCode})');
    }
  }
}