package com.xoiper.android.core.data.model

enum class SipTransport {
    UDP, TCP, TLS
}

data class SipAccountConfig(
    val domain: String = "",
    val port: Int = 5060,
    val username: String = "",
    val password: String = "",
    val authUsername: String = "",
    val transport: SipTransport = SipTransport.UDP
) {
    val sipUri: String
        get() = "sip:$username@$domain:$port"

    fun isValid(): Boolean {
        return domain.isNotBlank() &&
                username.isNotBlank() &&
                port in 1..65535
    }
}
