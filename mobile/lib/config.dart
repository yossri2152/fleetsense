/// Adresses de l'API. Surchargeables : flutter run --dart-define=API_BASE=http://192.168.1.20:8080
class AppConfig {
  static const apiBase = String.fromEnvironment('API_BASE', defaultValue: 'http://localhost:8080');
  static const keycloakBase = String.fromEnvironment('KEYCLOAK_BASE', defaultValue: 'http://localhost:8180');
  static const realm = 'fleetsense';
  static const clientId = 'fleetsense-mobile';
}