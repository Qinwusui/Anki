package xyz.liusui.anki.routing

import io.ktor.http.*
import io.ktor.http.content.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.io.File
import java.util.*

fun Route.uploadRoutes() {
    val uploadDir = File("uploads")
    if (!uploadDir.exists()) uploadDir.mkdirs()

    post("/upload") {
        val multipart = call.receiveMultipart()
        var fileName = ""
        
        multipart.forEachPart { part ->
            if (part is PartData.FileItem) {
                val ext = part.originalFileName?.substringAfterLast(".") ?: "jpg"
                fileName = "${UUID.randomUUID()}.$ext"
                val file = File(uploadDir, fileName)
                part.streamProvider().use { input ->
                    file.outputStream().buffered().use { output ->
                        input.copyTo(output)
                    }
                }
            }
            part.dispose()
        }
        
        if (fileName.isNotEmpty()) {
            call.respond(mapOf("url" to "/uploads/$fileName"))
        } else {
            call.respond(HttpStatusCode.BadRequest, "No file uploaded")
        }
    }
}
