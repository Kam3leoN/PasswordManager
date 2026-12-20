package com.kam.kampm.data

import com.kam.kampm.security.MetadataCipher

internal fun PasswordEntry.withEncryptedMetadata(): PasswordEntry = copy(
    title = MetadataCipher.encrypt(title),
    username = MetadataCipher.encrypt(username),
    url = MetadataCipher.encrypt(url)
)

internal fun PasswordEntry.withDecryptedMetadata(): PasswordEntry = copy(
    title = MetadataCipher.decrypt(title),
    username = MetadataCipher.decrypt(username),
    url = MetadataCipher.decrypt(url)
)

internal fun ApiKeyEntry.withEncryptedMetadata(): ApiKeyEntry = copy(
    serviceName = MetadataCipher.encrypt(serviceName)
)

internal fun ApiKeyEntry.withDecryptedMetadata(): ApiKeyEntry = copy(
    serviceName = MetadataCipher.decrypt(serviceName)
)

internal fun Category.withEncryptedMetadata(): Category = copy(
    name = MetadataCipher.encrypt(name)
)

internal fun Category.withDecryptedMetadata(): Category = copy(
    name = MetadataCipher.decrypt(name)
)

internal fun PasskeyEntry.withEncryptedMetadata(): PasskeyEntry = copy(
    rpId = MetadataCipher.encrypt(rpId),
    rpName = MetadataCipher.encrypt(rpName),
    userName = MetadataCipher.encrypt(userName),
    userDisplayName = MetadataCipher.encrypt(userDisplayName)
)

internal fun PasskeyEntry.withDecryptedMetadata(): PasskeyEntry = copy(
    rpId = MetadataCipher.decrypt(rpId),
    rpName = MetadataCipher.decrypt(rpName),
    userName = MetadataCipher.decrypt(userName),
    userDisplayName = MetadataCipher.decrypt(userDisplayName)
)
