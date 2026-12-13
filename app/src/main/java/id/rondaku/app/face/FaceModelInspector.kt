package id.rondaku.app.face

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

object FaceModelInspector {

    fun inspect(context: Context, assetName: String): String {
        val modelBytes = context.assets.open(assetName).use {
            it.readBytes()
        }

        val modelBuffer = ByteBuffer
            .allocateDirect(modelBytes.size)
            .order(ByteOrder.nativeOrder())

        modelBuffer.put(modelBytes)
        modelBuffer.rewind()

        val interpreter = Interpreter(modelBuffer)

        return try {
            buildString {
                appendLine("MODEL: $assetName")
                appendLine("INPUTS: ${interpreter.inputTensorCount}")

                for (i in 0 until interpreter.inputTensorCount) {
                    val tensor = interpreter.getInputTensor(i)
                    appendLine(
                        "Input $i: shape=${tensor.shape().contentToString()}, " +
                            "type=${tensor.dataType()}"
                    )
                }

                appendLine("OUTPUTS: ${interpreter.outputTensorCount}")

                for (i in 0 until interpreter.outputTensorCount) {
                    val tensor = interpreter.getOutputTensor(i)
                    appendLine(
                        "Output $i: shape=${tensor.shape().contentToString()}, " +
                            "type=${tensor.dataType()}"
                    )
                }
            }
        } finally {
            interpreter.close()
        }
    }
}
