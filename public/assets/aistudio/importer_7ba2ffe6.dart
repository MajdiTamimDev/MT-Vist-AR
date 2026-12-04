================================================================================
import 'dart:typed_data';
import 'dart:math' as math;

class MtVistImporter {
  static double radialFactor(double x, double y, double cx, double cy, double maxRad) {
    final dx = x - cx;
    final dy = y - cy;
    final dist = math.sqrt(dx * dx + dy * dy);
    if (maxRad <= 0.0) return 0.0;
    return (dist / maxRad).clamp(0.0, 1.0);
  }

  static Uint8List buildPayloadBytes(List<int> raw) {
    final builder = BytesBuilder(copy: false);
    builder.add(raw);
    return builder.toBytes();
  }
}

