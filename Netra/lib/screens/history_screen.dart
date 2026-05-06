import 'package:flutter/material.dart';
import '../models/detection_history.dart';
import '../services/history_service.dart';

class HistoryScreen extends StatefulWidget {
  const HistoryScreen({super.key});

  @override
  State<HistoryScreen> createState() => _HistoryScreenState();
}

class _HistoryScreenState extends State<HistoryScreen> {
  final HistoryService _historyService = HistoryService();
  List<DetectionHistoryItem> _items = [];
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _loadHistory();
  }

  Future<void> _loadHistory() async {
    setState(() => _loading = true);
    final items = await _historyService.getHistory();
    setState(() {
      _items = items;
      _loading = false;
    });
  }

  Future<void> _deleteItem(String id) async {
    await _historyService.deleteHistoryItem(id);
    _loadHistory();
  }

  Future<void> _clearAll() async {
    await _historyService.clearHistory();
    _loadHistory();
  }

  void _showDeleteConfirm(String id) {
    showDialog(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Delete Record', style: TextStyle(fontSize: 24)),
        content: const Text(
          'Are you sure you want to delete this record?',
          style: TextStyle(fontSize: 18),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context),
            child: const Text('Cancel', style: TextStyle(fontSize: 18)),
          ),
          TextButton(
            onPressed: () {
              Navigator.pop(context);
              _deleteItem(id);
            },
            child: const Text(
              'Delete',
              style: TextStyle(fontSize: 18, color: Colors.red),
            ),
          ),
        ],
      ),
    );
  }

  Color _getDangerColor(String level) {
    if (level == 'HIGH') return Colors.red;
    if (level == 'MEDIUM') return Colors.orange;
    return Colors.green;
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Semantics(
          label: 'History Screen',
          child: const Text('History', style: TextStyle(fontSize: 24)),
        ),
      ),
      body: _loading
          ? const Center(
              child: CircularProgressIndicator(color: Colors.amber))
          : RefreshIndicator(
              onRefresh: _loadHistory,
              child: ListView.builder(
                itemCount: _items.length,
                itemBuilder: (context, index) {
                  final item = _items[index];
                  return Semantics(
                    label:
                        'Detection. ${item.label}, at ${item.distance} meters. Danger level ${item.dangerLevel}',
                    child: Card(
                      margin: const EdgeInsets.symmetric(
                          horizontal: 16, vertical: 8),
                      child: ListTile(
                        leading: CircleAvatar(
                          backgroundColor:
                              _getDangerColor(item.dangerLevel),
                        ),
                        title: Text(
                          item.label,
                          style: const TextStyle(
                              fontSize: 22, fontWeight: FontWeight.bold),
                        ),
                        subtitle: Text(
                          '${item.distance}m away\n${item.timestamp.toLocal()}',
                          style: const TextStyle(fontSize: 18),
                        ),
                        onLongPress: () => _showDeleteConfirm(item.id),
                      ),
                    ),
                  );
                },
              ),
            ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: _clearAll,
        label: const Text('Clear All', style: TextStyle(fontSize: 18)),
        icon: const Icon(Icons.delete_sweep),
        backgroundColor: Colors.red,
      ),
    );
  }
}