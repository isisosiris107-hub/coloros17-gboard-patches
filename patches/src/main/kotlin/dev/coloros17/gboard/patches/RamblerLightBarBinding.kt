package dev.coloros17.gboard.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import java.util.logging.Logger

private const val RUNTIME_SHADER_TYPE = "Landroid/graphics/RuntimeShader;"
private const val DRAWABLE_TYPE = "Landroid/graphics/drawable/Drawable;"
private const val LIGHT_BAR_EXTENSION_CLASS =
    "Ldev/coloros17/gboard/extension/dictation/RamblerLightBar;"

/**
 * Tells the extension which Gboard class draws Rambler's light bar, so the ColorOS theme can leave
 * it alone.
 *
 * This only reads Gboard's classes and never changes them. GboardWu checks its own fingerprints of
 * the light bar and of its controller, and stops patching if another patch modified them.
 */
internal fun bindRamblerLightBar() {
    val drawableType = findRamblerLightBarDrawable()
    if (drawableType == null) {
        Logger.getLogger("ColorOS 17 UI & Glass").warning(
            "Rambler's light bar was not found in this Gboard version, so \"Keep dictation animation\" " +
                "cannot protect it.",
        )
        return
    }

    val className = drawableType.removeSurrounding("L", ";").replace('/', '.')
    mutableClassDefBy(LIGHT_BAR_EXTENSION_CLASS).methods
        .single { it.name == "drawableClassName" }
        .addInstructions(
            0,
            """
                const-string v0, "$className"
                return-object v0
            """.trimIndent(),
        )
}

/**
 * Finds the light bar's shader by its AGSL source, then the Drawable that owns that shader.
 *
 * Adapted from resolveWaveformTargets() in abotmaker/gboard-rambler-enhancements (GPL-3.0),
 * https://github.com/abotmaker/gboard-rambler-enhancements
 */
private fun findRamblerLightBarDrawable(): String? {
    val shaderTypes = mutableListOf<String>()
    classDefForEach { cls ->
        if (cls.superclass == RUNTIME_SHADER_TYPE && cls.hasRamblerShaderSource()) {
            shaderTypes += cls.type
        }
    }
    val shaderType = shaderTypes.singleOrNull() ?: return null

    val drawableTypes = mutableListOf<String>()
    classDefForEach { cls ->
        if (cls.superclass == DRAWABLE_TYPE && cls.fields.any { field ->
                field.type == shaderType && field.accessFlags and AccessFlags.STATIC.value == 0
            }
        ) {
            drawableTypes += cls.type
        }
    }
    return drawableTypes.singleOrNull()
}

private fun ClassDef.hasRamblerShaderSource(): Boolean = methods.any { method ->
    method.implementation?.instructions?.any { instruction ->
        val source = ((instruction as? ReferenceInstruction)?.reference as? StringReference)?.string
        source != null && "uniform float globalAlpha;" in source && "featuredRoundedRect" in source
    } == true
}
