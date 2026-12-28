import 'package:flutter/material.dart';

import 'api.dart';
import 'auth.dart';
import 'screens/login_screen.dart';
import 'screens/missions_screen.dart';

void main() => runApp(const FleetSenseApp());

class FleetSenseApp extends StatelessWidget {
  const FleetSenseApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'FleetSense Conducteur',
      theme: ThemeData(colorSchemeSeed: const Color(0xFF0B6E4F), useMaterial3: true),
      home: const RootPage(),
    );
  }
}

class RootPage extends StatefulWidget {
  const RootPage({super.key});

  @override
  State<RootPage> createState() => _RootPageState();
}

class _RootPageState extends State<RootPage> {
  final _auth = AuthService();
  late final MissionApi _api = MissionApi(_auth);

  @override
  Widget build(BuildContext context) {
    if (_auth.isLoggedIn) {
      return MissionsScreen(
        api: _api,
        username: _auth.username ?? '',
        onLogout: () => setState(_auth.logout),
      );
    }
    return LoginScreen(auth: _auth, onLoggedIn: () => setState(() {}));
  }
}