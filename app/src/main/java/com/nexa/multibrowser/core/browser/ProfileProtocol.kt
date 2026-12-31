package com.nexa.multibrowser.core.browser

/** Messenger protocol shared by the UI process and each profile process. */
object ProfileProtocol {
    const val APP_HOME_URL = "https://nexa.home/"
    const val MSG_ATTACH = 1
    const val MSG_DETACH = 2
    const val MSG_RELAYOUT = 3
    const val MSG_NAVIGATE = 10
    const val MSG_BACK = 11
    const val MSG_FORWARD = 12
    const val MSG_RELOAD = 13
    const val MSG_STOP = 14
    const val MSG_HOME = 15
    const val MSG_SET_HOME = 16
    const val MSG_APP_HOME = 17
    const val MSG_RESTORE = 18
    const val MSG_SET_HOME_SHORTCUTS = 19
    const val MSG_SET_UA = 20
    const val MSG_SET_LANGUAGE = 21
    const val MSG_CLEAR_COOKIES = 30
    const val MSG_CLEAR_SESSION_COOKIES = 31
    const val MSG_SET_COOKIE = 32
    const val MSG_GET_COOKIES = 33
    const val MSG_CLEAR_DATA = 34
    const val MSG_CLEAR_HISTORY = 35
    const val MSG_SET_ZOOM = 43
    const val MSG_ZOOM_IN = 44
    const val MSG_ZOOM_OUT = 45
    const val MSG_RESET_ZOOM = 46
    const val MSG_SET_PAGE_FOCUSABLE = 47
    const val MSG_SET_EDITABLE_VALUE = 48

    const val MSG_STATE = 101
    const val MSG_COOKIES = 102
    const val MSG_ERROR = 103
    const val MSG_HOME_SHORTCUT = 105
    const val MSG_PAGE_TOUCHED = 106
    const val MSG_PAGE_BACK = 107
    const val MSG_PAGE_EDITOR = 108

    const val KEY_ACTIVITY_TOKEN = "activityToken"
    const val KEY_DISPLAY_ID = "displayId"
    const val KEY_WIDTH = "width"
    const val KEY_HEIGHT = "height"
    const val KEY_X = "x"
    const val KEY_Y = "y"
    const val KEY_FOCUSABLE = "focusable"
    const val KEY_URL = "url"
    const val KEY_TITLE = "title"
    const val KEY_LOADING = "loading"
    const val KEY_PROGRESS = "progress"
    const val KEY_CAN_GO_BACK = "canGoBack"
    const val KEY_CAN_GO_FORWARD = "canGoForward"
    const val KEY_SECURE = "secure"
    const val KEY_PROFILE_ID = "profileId"
    const val KEY_USER_AGENT = "userAgent"
    const val KEY_LANGUAGE = "language"
    const val KEY_COOKIE = "cookie"
    const val KEY_COOKIES = "cookies"
    const val KEY_MESSAGE = "message"
    const val KEY_REQUEST_ID = "requestId"
    const val KEY_SHORTCUTS = "shortcuts"
    const val KEY_TARGET_WINDOW = "targetWindow"
    const val KEY_ZOOM = "zoom"
    const val KEY_FIELD_JSON = "fieldJson"
    const val KEY_FIELD_KEY = "fieldKey"
    const val KEY_FIELD_VALUE = "fieldValue"
}
