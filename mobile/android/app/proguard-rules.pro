# ONNX Runtime (flutter_onnxruntime, A8) reaches its Java classes by reflection; R8 must keep them
-keep class ai.onnxruntime.** { *; }
