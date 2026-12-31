package com.nexa.multibrowser.core.browser

import org.json.JSONObject

/**
 * Metadata for the single page field explicitly being edited by the user.
 * Password values are deliberately left blank by the renderer; they are never
 * sent to the UI process or logged.
 */
data class EditableField(
    val key: String,
    val tagName: String,
    val inputType: String,
    val value: String,
    val placeholder: String,
    val name: String,
    val id: String
) {
    val isPassword: Boolean get() = inputType.equals("password", ignoreCase = true)
    val isMultiline: Boolean get() =
        tagName.equals("TEXTAREA", ignoreCase = true) ||
            inputType.equals("contenteditable", ignoreCase = true)

    companion object {
        fun fromJson(json: JSONObject): EditableField? {
            val key = json.optString("key").trim()
            if (key.isEmpty()) return null
            return EditableField(
                key = key,
                tagName = json.optString("tagName", "INPUT"),
                inputType = json.optString("inputType", "text"),
                value = json.optString("value", ""),
                placeholder = json.optString("placeholder", ""),
                name = json.optString("name", ""),
                id = json.optString("id", "")
            )
        }
    }
}
