import com.stickerlauncher.feature.editor.ManagedAssetPathPolicy
import java.io.File
import kotlin.io.path.createTempDirectory

fun main() {
    val root = createTempDirectory("sticker-launcher-policy-").toFile()
    try {
        val inside = ManagedAssetPathPolicy.resolve(root, "sticker-assets/cat.webp")
        check(inside != null) { "Managed asset path should be accepted" }
        check(ManagedAssetPathPolicy.resolve(root, "sticker-assets/../../secret.webp") == null) {
            "Traversal path must be rejected"
        }
        check(ManagedAssetPathPolicy.resolve(root, File(root.parentFile, "outside.webp").absolutePath) == null) {
            "External absolute path must be rejected"
        }
        println("PASS: managed path accepted; traversal and external paths rejected")
    } finally {
        root.deleteRecursively()
    }
}
