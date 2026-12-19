package dev.sebastiano.bravissima.protocol.grpc

import io.grpc.BindableService
import io.grpc.MethodDescriptor
import io.grpc.ServerServiceDefinition
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import io.grpc.stub.ServerCalls
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GrpcClientTest {
    private object Bytes : MethodDescriptor.Marshaller<ByteArray> {
        override fun stream(value: ByteArray): InputStream = ByteArrayInputStream(value)
        override fun parse(stream: InputStream): ByteArray = stream.readBytes()
    }
    private fun method(name: String) = MethodDescriptor.newBuilder<ByteArray, ByteArray>()
        .setType(MethodDescriptor.MethodType.UNARY)
        .setFullMethodName("${GrpcProtocol.SERVICE}/$name")
        .setRequestMarshaller(Bytes)
        .setResponseMarshaller(Bytes)
        .build()

    private fun varint(v: Long): ByteArray {
        var x = v; val out = ArrayList<Byte>()
        while (x > 0x7FL) { out += ((x.toInt() and 0x7F) or 0x80).toByte(); x = x ushr 7 }
        out += (x.toInt() and 0x7F).toByte(); return out.toByteArray()
    }
    private fun fld(n: Int, b: ByteArray) = byteArrayOf(((n shl 3) or 2).toByte()) + varint(b.size.toLong()) + b
    private fun s(n: Int, v: String) = fld(n, v.toByteArray())

    @Test
    fun handshakesFetchesStatesAndExecutesAgainstLocalGrpcServer() = runBlocking {
        val hmac = ByteArray(32) { (it + 1).toByte() }
        val calls = CopyOnWriteArrayList<String>()
        val service = object : BindableService {
            override fun bindService(): ServerServiceDefinition =
                ServerServiceDefinition.builder(GrpcProtocol.SERVICE)
                    .addMethod(method("ConfirmSignin"), ServerCalls.asyncUnaryCall { req, obs ->
                        calls += "signin:${req.size}"
                        obs.onNext(ByteArray(0)); obs.onCompleted()
                    })
                    .addMethod(method("ConfirmKeys"), ServerCalls.asyncUnaryCall { req, obs ->
                        calls += "keys:${req.size}"
                        obs.onNext(ByteArray(0)); obs.onCompleted()
                    })
                    .addMethod(method("GetSessionRandom"), ServerCalls.asyncUnaryCall { _, obs ->
                        obs.onNext(fld(1, ByteArray(8) { 1 }) + fld(2, ByteArray(32) { 2 }) + s(3, "sid-1"))
                        obs.onCompleted()
                    })
                    .addMethod(method("GetStatesWithAuth"), ServerCalls.asyncUnaryCall { req, obs ->
                        calls += "states:${req.size}"
                        obs.onNext(fld(2, fld(1, s(1, "playback_control.title") + fld(4, s(1, "Example Track")))))
                        obs.onCompleted()
                    })
                    .addMethod(method("ExecCommandWithAuth"), ServerCalls.asyncUnaryCall { _, obs ->
                        calls += "exec"
                        obs.onNext(byteArrayOf(0x08, 0x01)); obs.onCompleted()
                    })
                    .build()
        }
        val server = NettyServerBuilder.forPort(0).addService(service).build().start()
        try {
            val client = GrpcClient("127.0.0.1", server.port, timeoutMs = 3_000)
            client.connect(GrpcKeyMaterial("device-1", "key-1", hmac))
            val states = client.getStates(listOf("playback_control.title"))
            assertEquals(GrpcValue.Text("Example Track"), states["playback_control.title"])
            assertTrue(client.execCommand("speaker_sound_setting.sw_phase", GrpcValue.Text("180")))
            assertTrue(calls.any { it.startsWith("signin") })
            assertTrue(calls.any { it.startsWith("keys") })
            assertTrue(calls.any { it.startsWith("states") })
            assertTrue(calls.contains("exec"))
            client.close()
        } finally {
            server.shutdownNow()
        }
    }
}
