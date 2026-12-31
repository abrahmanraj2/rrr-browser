package com.nexa.multibrowser.core.model

object Defaults {
    val profiles = listOf(
        ProfileEntity(1, "P01", languageTag = "en-US"),
        ProfileEntity(2, "P02", languageTag = "en-GB"),
        ProfileEntity(3, "P03", languageTag = "bn-BD"),
        ProfileEntity(4, "P04", languageTag = "en-US")
    )

    val userAgents = listOf(
        UserAgentPresetEntity(name = "Update Msgnr-573", userAgent = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36", isPreset = true),
        UserAgentPresetEntity(name = "Update FB-574", userAgent = "Mozilla/5.0 (Linux; Android 13; SM-S918B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/129.0.0.0 Mobile Safari/537.36", isPreset = true),
        UserAgentPresetEntity(name = "Update Lite-523", userAgent = "Mozilla/5.0 (Linux; Android 12; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36", isPreset = true),
        UserAgentPresetEntity(name = "SM J3 Msngr-138", userAgent = "Mozilla/5.0 (Linux; Android 8.1.0; SM-J330F) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36", isPreset = true),
        UserAgentPresetEntity(name = "iP 5S Msngr-138", userAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 12_5_7 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/12.1.2 Mobile/15E148 Safari/604.1", isPreset = true),
        UserAgentPresetEntity(name = "iP_messenger_209", userAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 15_7 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/15.6 Mobile/15E148 Safari/604.1", isPreset = true),
        UserAgentPresetEntity(name = "iphone_lite-488", userAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 16_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/16.0 Mobile/15E148 Safari/604.1", isPreset = true),
        UserAgentPresetEntity(name = "iP_official_566", userAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1", isPreset = true),
        UserAgentPresetEntity(name = "Samsung official", userAgent = "Mozilla/5.0 (Linux; Android 14; SM-S918B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36", isPreset = true),
        UserAgentPresetEntity(name = "Android Tablet", userAgent = "Mozilla/5.0 (Linux; Android 14; SM-X910) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36", isPreset = true),
        UserAgentPresetEntity(name = "Samsung Galaxy Tab", userAgent = "Mozilla/5.0 (Linux; Android 14; SM-X716B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36", isPreset = true),
        UserAgentPresetEntity(name = "iPhone 15 Pro", userAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1", isPreset = true),
        UserAgentPresetEntity(name = "iPhone SE", userAgent = "Mozilla/5.0 (iPhone; CPU iPhone OS 16_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/16.0 Mobile/15E148 Safari/604.1", isPreset = true),
        UserAgentPresetEntity(name = "iPad Pro", userAgent = "Mozilla/5.0 (iPad; CPU OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1", isPreset = true),
        UserAgentPresetEntity(name = "iPad Mini", userAgent = "Mozilla/5.0 (iPad; CPU OS 16_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/16.0 Mobile/15E148 Safari/604.1", isPreset = true),
        UserAgentPresetEntity(name = "Windows 11 Desktop", userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36", isPreset = true),
        UserAgentPresetEntity(name = "macOS Desktop", userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_5) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Safari/605.1.15", isPreset = true),
        UserAgentPresetEntity(name = "ChromeOS Laptop", userAgent = "Mozilla/5.0 (X11; CrOS x86_64 14541.0.0) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36", isPreset = true),
        UserAgentPresetEntity(name = "Windows-7 fb", userAgent = "Mozilla/5.0 (Windows NT 6.1; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36", isPreset = true),
        UserAgentPresetEntity(name = "Windows-10 fb", userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36", isPreset = true),
        UserAgentPresetEntity(name = "Default Android", userAgent = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36", isPreset = true),
        UserAgentPresetEntity(name = "Default Desktop", userAgent = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36", isPreset = true)
    )

    val shortcuts = listOf(
        "Home" to "https://www.google.com",
        "Method MSG" to "https://example.com/",
        "Forget Pass" to "https://example.com/",
        "Profile" to "https://example.com/",
        "Friend" to "https://example.com/",
        "Email" to "https://mail.google.com",
        "2factor" to "https://example.com/",
        "2FA_Site" to "https://example.com/",
        "Inboxes mail" to "https://mail.google.com",
        "email-fake" to "https://example.com/",
        "Log in device" to "https://example.com/",
        "Group" to "https://example.com/"
    ).mapIndexed { index, item ->
        ShortcutEntity(
            name = item.first,
            url = item.second,
            profileId = index % 4 + 1,
            windowId = index % 4 + 1,
            position = index
        )
    }
}
