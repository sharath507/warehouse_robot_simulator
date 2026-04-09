package com.example.werhouse_bot.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.graphics.Bitmap
import com.example.werhouse_bot.model.*
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.Collections
import kotlin.concurrent.thread

class WebServerManager(
    private val context: Context,
    private val onTaskReceived: (RobotTaskRequest) -> Unit,
    private val onCommandReceived: (RobotCommand) -> Unit,
    private val getCurrentCameraFrame: () -> Bitmap? = { null }
) {
    private var serverSocket: ServerSocket? = null
    private var isRunning = false
    private val gson = Gson()
    
    private val _connectedClients = MutableSharedFlow<Int>()
    val connectedClients = _connectedClients.asSharedFlow()
    
    private var clientCount = 0
    
    fun startServer(port: Int = 8080): Boolean {
        return try {
            serverSocket = ServerSocket(port)
            isRunning = true
            thread { listenForConnections() }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
    
    fun stopServer() {
        isRunning = false
        serverSocket?.close()
    }
    private fun listenForConnections() {
        while (isRunning) {
            try {
                val client = serverSocket?.accept()

                client?.let { socket ->
                    thread {
                        handleClient(socket)
                    }
                }

            } catch (e: Exception) {
                if (isRunning) {
                    println("🌐 Server connection error: ${e.message}")
                    e.printStackTrace()
                }
            }
        }
    }
//    private fun listenForConnections() {
//        while (isRunning) {
//            try {
//                val client = serverSocket?.accept()
//                client?.let { handleClient(it) }
//            } catch (e: Exception) {
//                if (isRunning) e.printStackTrace()
//            }
//        }
//    }
private fun handleClient(socket: Socket) {
    try {
        val input = socket.getInputStream()
        val output = socket.getOutputStream()
        val reader = BufferedReader(InputStreamReader(input))

        // Read first request line
        val requestLine = reader.readLine()

        if (requestLine == null) {
            socket.close()
            return
        }

        println("🌐 Request: $requestLine")

        val parts = requestLine.split(" ")

        if (parts.size < 3) {
            sendResponse(output, 400, "Invalid Request")
            socket.close()
            return
        }

        val method = parts[0]
        val rawPath = parts[1]
        val path = rawPath.substringBefore("?")

        // Read headers
        var contentLength = 0
        var line: String?

        while (true) {
            line = reader.readLine()
            if (line == null || line.isEmpty()) break

            if (line.startsWith("Content-Length:", ignoreCase = true)) {
                contentLength =
                    line.substringAfter(":").trim().toIntOrNull() ?: 0
            }
        }

        // Read body ONLY ONCE
        val body = if (contentLength > 0) {
            val buffer = CharArray(contentLength)
            reader.read(buffer, 0, contentLength)
            String(buffer)
        } else {
            ""
        }

        println("🌐 Method: $method")
        println("🌐 Path: $rawPath")
        println("🌐 Body: $body")

        // Route request
        when {
            method == "POST" && path == "/task" -> {
                handleTaskRequest(body, output)
            }

            method == "POST" && path == "/command" -> {
                handleCommandRequest(body, output)
            }

            method == "GET" && path == "/status" -> {
                handleStatusRequest(output)
            }

            method == "GET" && path == "/camera-stream" -> {
                handleCameraStreamRequest(output)
            }

            method == "GET" && path == "/" -> {
                sendWebPage(output)
            }

            else -> {
                send404(output)
            }
        }

    } catch (e: Exception) {
        println("🌐 Client error: ${e.message}")
        e.printStackTrace()
    } finally {
        try {
            socket.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
//    private fun handleClient(socket: Socket) {
//        try {
//            val input = socket.getInputStream()
//            val output = socket.getOutputStream()
//            val reader = BufferedReader(InputStreamReader(input))
//
//            // Read HTTP request
//            val requestLine = reader.readLine()
//            if (requestLine == null) return
//
//            println("🌐 HTTP Request: $requestLine")
//
//            val parts = requestLine.split(" ")
//            if (parts.size < 3) return
//
//            val method = parts[0]
//            val path = parts[1]
//
//            println("🌐 Method: $method, Path: $path")
//
//            // Read headers
//            var contentLength = 0
//            var line: String?
//            while (reader.readLine().also { line = it } != null && line!!.isNotEmpty()) {
//                if (line!!.startsWith("Content-Length:")) {
//                    contentLength = line!!.substring("Content-Length:".length).trim().toInt()
//                }
//            }
//
//            // Read body if present
//            val body = if (contentLength > 0) {
//                val bodyChars = CharArray(contentLength)
//                reader.read(bodyChars, 0, contentLength)
//                String(bodyChars)
//            } else {
//                ""
//            }
//
//            println("🌐 Body: $body")
//
//            // Route request
//            when {
//                method == "POST" && path == "/task" -> {
//                    println("🌐 Routing to /task endpoint")
//                    handleTaskRequest(reader, output)
//                }
//                method == "POST" && path == "/command" -> {
//                    println("🌐 Routing to /command endpoint")
//                    handleCommandRequest(reader, output)
//                }
//                method == "GET" && path == "/status" -> {
//                    println("🌐 Routing to /status endpoint")
//                    handleStatusRequest(output)
//                }
//                method == "GET" && path == "/camera-stream" -> {
//                    println("🌐 Routing to /camera-stream endpoint")
//                    handleCameraStreamRequest(output)
//                }
//                method == "GET" && path == "/" -> {
//                    println("🌐 Routing to / endpoint")
//                    sendWebPage(output)
//                }
//                else -> {
//                    println("🌐 404 - Unknown endpoint: $method $path")
//                    send404(output)
//                }
//            }
//
//        } catch (e: Exception) {
//            println("🌐 Error handling client: ${e.message}")
//            e.printStackTrace()
//        } finally {
//            try {
//                socket.close()
//            } catch (e: Exception) {
//                println("🌐 Error closing socket: ${e.message}")
//            }
//        }
//    }
private fun handleTaskRequest(body: String, output: OutputStream) {
    try {
        println("📦 Task body: $body")

        val taskRequest =
            gson.fromJson(body, RobotTaskRequest::class.java)

        println("📦 Task received: ${taskRequest.packageNumber}")

        sendResponse(output, 200, "Task received successfully")

        thread {
            try {
                onTaskReceived(taskRequest)
            } catch (e: Exception) {
                println("📦 Task callback error: ${e.message}")
            }
        }

    } catch (e: Exception) {
        e.printStackTrace()
        sendResponse(output, 400, "Invalid task request")
    }
}
//    private fun handleTaskRequest(input: BufferedReader, output: OutputStream) {
//        try {
//            println("📦 Task request received")
//            val contentLength = getContentLength(input)
//            println("📦 Content-Length: $contentLength")
//
//            val body = if (contentLength > 0) {
//                val buffer = CharArray(contentLength)
//                input.read(buffer, 0, contentLength)
//                String(buffer)
//            } else {
//                ""
//            }
//
//            println("📦 Request body: $body")
//
//            val taskRequest = gson.fromJson(body, RobotTaskRequest::class.java)
//            println("📦 Parsed task: ${taskRequest.packageNumber} from ${taskRequest.pickLocation} to ${taskRequest.destinationLocation}")
//
//            // Send response immediately before processing
//            sendResponse(output, 200, "Task received successfully")
//            println("📦 Response sent to client")
//
//            // Process task asynchronously (non-blocking)
//            thread {
//                try {
//                    println("📦 Calling onTaskReceived callback")
//                    onTaskReceived(taskRequest)
//                    println("📦 onTaskReceived callback completed")
//                } catch (e: Exception) {
//                    println("🌐 Error processing task: ${e.message}")
//                    e.printStackTrace()
//                }
//            }
//        } catch (e: Exception) {
//            println("🌐 Error in handleTaskRequest: ${e.message}")
//            e.printStackTrace()
//            sendResponse(output, 400, "Invalid task request: ${e.message}")
//        }
//    }

    private fun handleCommandRequest(body: String, output: OutputStream) {
        try {
            println("🎮 Command body: $body")

            val command =
                gson.fromJson(body, RobotCommand::class.java)

            onCommandReceived(command)

            sendResponse(output, 200, "Command executed successfully")

        } catch (e: Exception) {
            e.printStackTrace()
            sendResponse(output, 400, "Invalid command request")
        }
    }
//    private fun handleCommandRequest(input: BufferedReader, output: OutputStream) {
//        try {
//            val contentLength = getContentLength(input)
//            val body = if (contentLength > 0) {
//                val buffer = CharArray(contentLength)
//                input.read(buffer, 0, contentLength)
//                String(buffer)
//            } else {
//                ""
//            }
//
//            val command = gson.fromJson(body, RobotCommand::class.java)
//            onCommandReceived(command)
//
//            sendResponse(output, 200, "Command executed successfully")
//        } catch (e: Exception) {
//            sendResponse(output, 400, "Invalid command request")
//        }
//    }
private fun handleStatusRequest(output: OutputStream) {
    try {
        val json = """
        {
            "status": "Idle",
            "location": "Home",
            "battery": "100%"
        }
        """.trimIndent()

        val response =
            "HTTP/1.1 200 OK\r\n" +
                    "Content-Type: application/json\r\n" +
                    "Content-Length: ${json.toByteArray().size}\r\n" +
                    "Access-Control-Allow-Origin: *\r\n" +
                    "Connection: close\r\n" +
                    "\r\n" +
                    json

        output.write(response.toByteArray())
        output.flush()

    } catch (e: Exception) {
        e.printStackTrace()
    }
}
//    private fun handleStatusRequest(output: OutputStream) {
//        // This would return current robot status
//        sendResponse(output, 200, "Robot status endpoint")
//    }
    
    private fun handleCameraStreamRequest(output: OutputStream) {
        try {
            println("📷 Camera stream request received")
            
            // Get current camera frame
            val bitmap = getCurrentCameraFrame()
            
            val jpegData = if (bitmap != null) {
                // Compress bitmap to JPEG
                val stream = java.io.ByteArrayOutputStream()
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 65, stream)
                stream.toByteArray()
            } else {
                val fallbackBitmap = android.graphics.Bitmap.createBitmap(
                    640,
                    360,
                    android.graphics.Bitmap.Config.ARGB_8888
                )
                val canvas = android.graphics.Canvas(fallbackBitmap)
                canvas.drawColor(android.graphics.Color.BLACK)
                val paint = android.graphics.Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 28f
                    isAntiAlias = true
                }
                canvas.drawText("NO CAMERA FRAME", 40f, 160f, paint)
                paint.textSize = 20f
                canvas.drawText("Check camera permission / stream", 40f, 200f, paint)

                val stream = java.io.ByteArrayOutputStream()
                fallbackBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 65, stream)
                stream.toByteArray()
            }
            
            val response = "HTTP/1.1 200 OK\r\n" +
                          "Content-Type: image/jpeg\r\n" +
                          "Content-Length: ${jpegData.size}\r\n" +
                          "Cache-Control: no-cache, no-store, must-revalidate\r\n" +
                          "Pragma: no-cache\r\n" +
                          "Access-Control-Allow-Origin: *\r\n" +
                          "Connection: close\r\n" +
                          "\r\n"
            
            println("📷 Sending camera response: ${jpegData.size} bytes")
            output.write(response.toByteArray())
            output.write(jpegData)
            output.flush()
            println("📷 Camera response sent successfully")
            
        } catch (e: Exception) {
            println("📷 Camera stream error: ${e.message}")
            e.printStackTrace()
            // If response fails, send a simple response
            sendResponse(output, 500, "Camera stream error: ${e.message}")
        }
    }
    
    private fun generateMockFrameData(): ByteArray {
        // Generate a simple JPEG-like byte array for demonstration
        // In real implementation, this would be actual camera frame data
        return "MOCK_FRAME_DATA".toByteArray()
    }
    
    private fun sendWebPage(output: OutputStream) {
        val serverIp = getDeviceIpAddress()
        val version = System.currentTimeMillis() // Cache-busting version
        val html = buildString {
            appendLine("<!DOCTYPE html>")
            appendLine("<html>")
            appendLine("<head>")
            appendLine("<title>Robot Control Panel</title>")
            appendLine("<style>")
            appendLine("body { font-family: Arial, sans-serif; margin: 20px; }")
            appendLine(".container { max-width: 600px; margin: 0 auto; }")
            appendLine(".form-group { margin: 15px 0; }")
            appendLine("label { display: block; margin-bottom: 5px; font-weight: bold; }")
            appendLine("input, select { width: 100%; padding: 8px; border: 1px solid #ccc; border-radius: 4px; }")
            appendLine("button { background: #007bff; color: white; padding: 10px 20px; border: none; border-radius: 4px; cursor: pointer; margin: 5px; }")
            appendLine("button:hover { background: #0056b3; }")
            appendLine(".status { background: #f8f9fa; padding: 10px; border-radius: 4px; margin: 10px 0; }")
            appendLine(".camera-feed { width: 100%; height: 200px; background: #000; border-radius: 4px; display: flex; align-items: center; justify-content: center; color: white; }")
            appendLine("</style>")
            appendLine("</head>")
            appendLine("<body>")
            appendLine("<div class=\"container\">")
            appendLine("<h1>🤖 Robot Control Panel</h1>")
            
            appendLine("<div class=\"status\">")
            appendLine("<h3>Connection Status: <span style=\"color: green;\">Connected</span></h3>")
            appendLine("<p>Control warehouse robot remotely</p>")
            appendLine("</div>")
            
            appendLine("<h2>Task Configuration</h2>")
            appendLine("<form id=\"taskForm\" onsubmit=\"return false;\">")
            appendLine("<div class=\"form-group\">")
            appendLine("<label for=\"packageNumber\">Package Number:</label>")
            appendLine("<input type=\"text\" id=\"packageNumber\" name=\"packageNumber\" placeholder=\"e.g., PKG-1234\" required>")
            appendLine("</div>")
            
            appendLine("<div class=\"form-group\">")
            appendLine("<label for=\"pickLocation\">Pick Location:</label>")
            appendLine("<select id=\"pickLocation\" name=\"pickLocation\" required>")
            appendLine("<option value=\"\">Select location</option>")
            appendLine("<option value=\"A1\">Rack A1</option>")
            appendLine("<option value=\"A2\">Rack A2</option>")
            appendLine("<option value=\"B1\">Rack B1</option>")
            appendLine("<option value=\"B2\">Rack B2</option>")
            appendLine("<option value=\"C1\">Rack C1</option>")
            appendLine("<option value=\"C2\">Rack C2</option>")
            appendLine("</select>")
            appendLine("</div>")
            
            appendLine("<div class=\"form-group\">")
            appendLine("<label for=\"destinationLocation\">Destination:</label>")
            appendLine("<select id=\"destinationLocation\" name=\"destinationLocation\" required>")
            appendLine("<option value=\"\">Select destination</option>")
            appendLine("<option value=\"D1\">Dock D1</option>")
            appendLine("<option value=\"D2\">Dock D2</option>")
            appendLine("<option value=\"E1\">Exit E1</option>")
            appendLine("<option value=\"E2\">Exit E2</option>")
            appendLine("</select>")
            appendLine("</div>")
            
            appendLine("<button type=\"button\" onclick=\"submitTask()\">🚀 Start Task</button>")
            appendLine("</form>")
            
            appendLine("<h2>Robot Controls</h2>")
            appendLine("<button onclick=\"sendCommand('ABORT_TASK')\">⏹️ Abort Task</button>")
            appendLine("<button onclick=\"sendCommand('RETURN_HOME')\">🏠 Return Home</button>")
            appendLine("<button onclick=\"sendCommand('GET_STATUS')\">📊 Get Status</button>")
            
            appendLine("<h2>Camera Feed</h2>")
            appendLine("<div class=\"camera-feed\">")
            appendLine("<img id=\"cameraImage\" src=\"/camera-stream?v=$version\" style=\"width: 100%; height: 200px; object-fit: cover; border-radius: 8px;\" alt=\"Live Camera Feed\" />")
            appendLine("<div style=\"margin-top: 8px; text-align: center;\">")
            appendLine("<small>📷 Live Camera Feed - Robot Device</small><br>")
            appendLine("<small id=\"cameraStatus\">Status: Connecting...</small>")
            appendLine("</div>")
            appendLine("</div>")
            
            appendLine("<div style=\"margin-top: 10px; text-align: center;\">")
            appendLine("<button onclick=\"toggleCamera()\" id=\"cameraToggle\">📷 Start Camera</button>")
            appendLine("<button onclick=\"refreshCamera()\">🔄 Refresh</button>")
            appendLine("</div>")
            
            appendLine("<h2>Robot Status</h2>")
            appendLine("<div id=\"statusDisplay\" class=\"status\">")
            appendLine("<p>Status: <span id=\"robotStatus\">Idle</span></p>")
            appendLine("<p>Location: <span id=\"robotLocation\">Home</span></p>")
            appendLine("<p>Battery: <span id=\"robotBattery\">100%</span></p>")
            appendLine("</div>")
            appendLine("</div>")
            
            appendLine("<script>")
            appendLine("const baseUrl = window.location.origin;")
            appendLine("const version = '$version'; // Cache-busting")
            appendLine("")
            appendLine("// Update status display")
            appendLine("function updateStatus(message) {")
            appendLine("const statusElement = document.getElementById('robotStatus');")
            appendLine("if (statusElement) {")
            appendLine("statusElement.textContent = message;")
            appendLine("}")
            appendLine("}")
            appendLine("")
            appendLine("// Submit task")
            appendLine("async function submitTask() {")
            appendLine("")
            appendLine("const formData = new FormData(document.getElementById('taskForm'));")
            appendLine("const task = {")
            appendLine("packageNumber: formData.get('packageNumber'),")
            appendLine("pickLocation: formData.get('pickLocation'),")
            appendLine("destinationLocation: formData.get('destinationLocation'),")
            appendLine("timestamp: Date.now()")
            appendLine("};")
            appendLine("")
            appendLine("try {")
            appendLine("const response = await fetch(baseUrl + '/task?v=' + version, {")
            appendLine("method: 'POST',")
            appendLine("headers: {")
            appendLine("'Content-Type': 'application/json',")
            appendLine("},")
            appendLine("body: JSON.stringify(task)")
            appendLine("});")
            appendLine("")
            appendLine("if (response.ok) {")
            appendLine("alert('Task sent successfully!');")
            appendLine("updateStatus('Task submitted');")
            appendLine("} else {")
            appendLine("alert('Failed to send task');")
            appendLine("}")
            appendLine("} catch (error) {")
            appendLine("alert('Error: ' + error.message);")
            appendLine("}")
            appendLine("}")
            appendLine("")
            appendLine("// Send commands")
            appendLine("async function sendCommand(commandType) {")
            appendLine("const command = {")
            appendLine("commandType: commandType,")
            appendLine("parameters: {},")
            appendLine("timestamp: Date.now()")
            appendLine("};")
            appendLine("")
            appendLine("try {")
            appendLine("const response = await fetch(baseUrl + '/command?v=' + version, {")
            appendLine("method: 'POST',")
            appendLine("headers: {")
            appendLine("'Content-Type': 'application/json',")
            appendLine("},")
            appendLine("body: JSON.stringify(command)")
            appendLine("});")
            appendLine("")
            appendLine("if (response.ok) {")
            appendLine("updateStatus('Command sent: ' + commandType);")
            appendLine("} else {")
            appendLine("alert('Failed to send command');")
            appendLine("}")
            appendLine("} catch (error) {")
            appendLine("alert('Error: ' + error.message);")
            appendLine("}")
            appendLine("}")
            appendLine("")
            appendLine("// Refresh camera feed")
            appendLine("function refreshCamera() {")
            appendLine("const cameraImage = document.getElementById('cameraImage');")
            appendLine("if (cameraImage) {")
            appendLine("cameraImage.src = baseUrl + '/camera-stream?v=' + version + '&t=' + new Date().getTime();")
            appendLine("}")
            appendLine("}")
            appendLine("")
            appendLine("// Toggle camera")
            appendLine("function toggleCamera() {")
            appendLine("const cameraImage = document.getElementById('cameraImage');")
            appendLine("const cameraStatus = document.getElementById('cameraStatus');")
            appendLine("if (cameraImage) {")
            appendLine("if (cameraImage.style.display === 'none') {")
            appendLine("cameraImage.style.display = 'block';")
            appendLine("if (cameraStatus) cameraStatus.textContent = 'Status: Connected';")
            appendLine("startCameraAutoRefresh();")
            appendLine("} else {")
            appendLine("cameraImage.style.display = 'none';")
            appendLine("if (cameraStatus) cameraStatus.textContent = 'Status: Paused';")
            appendLine("stopCameraAutoRefresh();")
            appendLine("}")
            appendLine("}")
            appendLine("}")
            appendLine("")
            appendLine("// Auto-refresh camera every 2 seconds")
            appendLine("let cameraAutoRefresh = null;")
            appendLine("function startCameraAutoRefresh() {")
            appendLine("if (cameraAutoRefresh) return;")
            appendLine("cameraAutoRefresh = setInterval(refreshCamera, 200);")
            appendLine("}")
            appendLine("function stopCameraAutoRefresh() {")
            appendLine("if (!cameraAutoRefresh) return;")
            appendLine("clearInterval(cameraAutoRefresh);")
            appendLine("cameraAutoRefresh = null;")
            appendLine("}")
            appendLine("")
            appendLine("// Auto-refresh status")
            appendLine("setInterval(() => {")
            appendLine("fetch(baseUrl + '/status?v=' + version)")
            appendLine(".then(response => response.json())")
            appendLine(".then(data => {")
            appendLine("document.getElementById('robotStatus').textContent = data.status || 'Unknown';")
            appendLine("document.getElementById('robotLocation').textContent = data.location || 'Unknown';")
            appendLine("document.getElementById('robotBattery').textContent = data.battery || 'Unknown%';")
            appendLine("})")
            appendLine(".catch(() => {")
            appendLine("// Ignore errors for demo")
            appendLine("});")
            appendLine("}, 2000);")
            appendLine("document.getElementById('cameraImage').onerror = function() {")
            appendLine("document.getElementById('cameraStatus').textContent = 'Status: Connection Error';")
            appendLine("};")
            appendLine("// Start refreshing immediately")
            appendLine("startCameraAutoRefresh();")
            appendLine("</script>")
            appendLine("</body>")
            appendLine("</html>")
        }
        
        sendHtmlResponse(output, html)
    }
    
    private fun getContentLength(input: BufferedReader): Int {
        var contentLength = 0
        var line: String?
        while (input.readLine().also { line = it } != null && line!!.isNotEmpty()) {
            if (line!!.startsWith("Content-Length:")) {
                contentLength = line!!.substring("Content-Length:".length).trim().toInt()
            }
        }
        return contentLength
    }

    private fun sendResponse(
        output: OutputStream,
        statusCode: Int,
        message: String
    ) {
        val bytes = message.toByteArray()

        val response =
            "HTTP/1.1 $statusCode ${getStatusText(statusCode)}\r\n" +
                    "Content-Type: text/plain\r\n" +
                    "Content-Length: ${bytes.size}\r\n" +
                    "Access-Control-Allow-Origin: *\r\n" +
                    "Connection: close\r\n" +
                    "\r\n"

        output.write(response.toByteArray())
        output.write(bytes)
        output.flush()
    }
    private fun sendHtmlResponse(output: OutputStream, html: String) {
        val response = "HTTP/1.1 200 OK\r\n" +
                      "Content-Type: text/html; charset=UTF-8\r\n" +
                      "Content-Length: ${html.toByteArray().size}\r\n" +
                      "Cache-Control: no-cache, no-store, must-revalidate\r\n" +
                      "Pragma: no-cache\r\n" +
                      "Expires: 0\r\n" +
                      "Access-Control-Allow-Origin: *\r\n" +
                      "Connection: close\r\n" +
                      "\r\n" +
                      html

        output.write(response.toByteArray())
        output.flush()
    }

    private fun send404(output: OutputStream) {
        sendResponse(output, 404, "Not Found")
    }

    private fun getStatusText(statusCode: Int): String {
        return when (statusCode) {
            200 -> "OK"
            400 -> "Bad Request"
            404 -> "Not Found"
            500 -> "Internal Server Error"
            else -> "Unknown"
        }
    }

//    private fun sendResponse(output: OutputStream, statusCode: Int, message: String) {
//        val response = "HTTP/1.1 $statusCode ${getStatusText(statusCode)}\r\n" +
//                "Content-Type: text/plain\r\n" +
//                "Content-Length: ${message.length}\r\n" +
//                "Access-Control-Allow-Origin: *\r\n" +
//                "Connection: close\r\n" +
//                "\r\n" +
//                message
//
//        output.write(response.toByteArray())
//        output.flush()
//    }

    private fun getDeviceIpAddress(): String {
        return try {
            // Try to get WiFi IP first
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (wifiManager != null) {
                val wifiInfo = wifiManager.connectionInfo
                if (wifiInfo != null) {
                    val ipAddress = wifiInfo.ipAddress
                    if (ipAddress != 0) {
                        val ip = formatIpAddress(ipAddress)
                        println("🌐 Detected WiFi IP: $ip")
                        return ip
                    }
                }
            }

            // Fallback to network interface enumeration
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            for (networkInterface in interfaces) {
                if (networkInterface.isUp && !networkInterface.isLoopback) {
                    val addresses = Collections.list(networkInterface.inetAddresses)
                    for (address in addresses) {
                        if (!address.isLoopbackAddress && address.hostAddress.indexOf(':') < 0) {
                            val ip = address.hostAddress
                            println("🌐 Detected network interface IP: $ip")
                            return ip
                        }
                    }
                }
            }

            // Final fallback to localhost
            println("🌐 No network IP found, using localhost")
            "127.0.0.1"
        } catch (e: Exception) {
            println("🌐 Error getting IP address: ${e.message}")
            "127.0.0.1"
        }
    }

    private fun formatIpAddress(ip: Int): String {
        return String.format(
            "%d.%d.%d.%d",
            (ip and 0xff),
            (ip shr 8 and 0xff),
            (ip shr 16 and 0xff),
            (ip shr 24 and 0xff)
        )
    }
}
