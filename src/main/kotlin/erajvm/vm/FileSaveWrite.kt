package erajvm.vm

import java.io.File
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.io.FileOutputStream

/**
 * File-backed [SaveWrite]: serializes [values] to a save slot file using Java
 * serialization. A later change can replace this with Emuera's binary format
 * ([EraBinaryWriter]) for byte compatibility.
 *
 * Mirrors Emuera's `SaveTo` which writes the save packet to `fileName`.
 */
class FileSaveWrite(private val saveDir: File) : SaveWrite {

    init {
        saveDir.mkdirs()
    }

    override fun save(fileName: String, values: Array<Any>) {
        File(saveDir, fileName).outputStream().use { out ->
            ObjectOutputStream(out).use { oos ->
                oos.writeObject(values)
            }
        }
    }
}

/**
 * File-backed [SaveRead]: deserializes a save slot file written by
 * [FileSaveWrite]. Returns null when the file doesn't exist.
 *
 * Mirrors Emuera's `LoadFrom` which reads the save packet from `fileName`.
 */
class FileSaveRead(private val saveDir: File) : SaveRead {

    override fun load(fileName: String): Array<Any>? {
        val file = File(saveDir, fileName)
        return if (!file.exists()) null else {
            file.inputStream().use { input ->
                ObjectInputStream(input).use { ois ->
                    ois.readObject() as? Array<Any>
                }
            }
        }
    }
}
