import 'dart:convert';

import 'package:http/http.dart' as http;

import 'config.dart';

class AuthException implements Exception {
  AuthException(this.message);
  final String message;

  @override
  String toString() => message;
}

/// Connexion Keycloak (client public fleetsense-mobile). Jetons gardes en memoire.
class AuthService {
  AuthService({http.Client? client}) : _client = client ?? http.Client();

  final http.Client _client;
  String? _accessToken;
  String? _refreshToken;
  DateTime? _expiresAt;
  String? username;

  bool get isLoggedIn => _accessToken != null;

  Uri get _tokenUri =>
      Uri.parse('${AppConfig.keycloakBase}/realms/${AppConfig.realm}/protocol/openid-connect/token');

  Future<void> login(String user, String password) async {
    final response = await _client.post(_tokenUri, body: {
      'grant_type': 'password',
      'client_id': AppConfig.clientId,
      'username': user,
      'password': password,
    });
    if (response.statusCode != 200) {
      throw AuthException(response.statusCode == 401
          ? 'Identifiants invalides'
          : 'Connexion impossible (code ${response.statusCode})');
    }
    _store(jsonDecode(response.body) as Map<String, dynamic>);
    username = user;
  }

  /// Jeton valide : renouvele automatiquement s'il expire dans moins de 30 s.
  Future<String> token() async {
    if (_accessToken == null) {
      throw AuthException('Non connect\u00e9');
    }
    final exp = _expiresAt;
    if (exp != null && DateTime.now().isAfter(exp.subtract(const Duration(seconds: 30)))) {
      await _refresh();
    }
    return _accessToken!;
  }

  Future<void> _refresh() async {
    final rt = _refreshToken;
    if (rt == null) {
      logout();
      throw AuthException('Session expir\u00e9e');
    }
    final response = await _client.post(_tokenUri, body: {
      'grant_type': 'refresh_token',
      'client_id': AppConfig.clientId,
      'refresh_token': rt,
    });
    if (response.statusCode != 200) {
      logout();
      throw AuthException('Session expir\u00e9e');
    }
    _store(jsonDecode(response.body) as Map<String, dynamic>);
  }

  void _store(Map<String, dynamic> j) {
    _accessToken = j['access_token'] as String;
    _refreshToken = j['refresh_token'] as String?;
    final seconds = (j['expires_in'] as num?)?.toInt() ?? 60;
    _expiresAt = DateTime.now().add(Duration(seconds: seconds));
  }

  void logout() {
    _accessToken = null;
    _refreshToken = null;
    _expiresAt = null;
    username = null;
  }
}