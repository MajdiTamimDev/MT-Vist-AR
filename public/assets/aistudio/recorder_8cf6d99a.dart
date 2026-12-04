================================================================================
import 'dart:typed_data';
import 'dart:math' as math;

class MtVistRecorder {
  Uint8List? overlayPng;

  Future<Uint8List?> captureStageBoundaryPng(bool hasStage) async {
    if (!hasStage) return null;
    final safeSize = math.max(1, overlayPng?.length ?? 1);
    return Uint8List(safeSize);
  }
}

