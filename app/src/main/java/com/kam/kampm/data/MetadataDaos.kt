package com.kam.kampm.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class MetadataPasswordDao(
    private val inner: PasswordDao
) : PasswordDao by inner {
    override fun getAllPasswords(): Flow<List<PasswordEntry>> =
        inner.getAllPasswords().map { list -> list.map { it.withDecryptedMetadata() } }

    override suspend fun getActivePasswordsList(): List<PasswordEntry> =
        inner.getActivePasswordsList().map { it.withDecryptedMetadata() }

    override fun searchPasswords(query: String): Flow<List<PasswordEntry>> =
        inner.getAllPasswords().map { list ->
            list.map { it.withDecryptedMetadata() }.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.username.contains(query, ignoreCase = true)
            }
        }

    override fun getPasswordById(id: Int): Flow<PasswordEntry?> =
        inner.getPasswordById(id).map { it?.withDecryptedMetadata() }

    override suspend fun getPasswordByIdSync(id: Int): PasswordEntry? =
        inner.getPasswordByIdSync(id)?.withDecryptedMetadata()

    override suspend fun getActivePasswordByIdSync(id: Int): PasswordEntry? =
        inner.getActivePasswordByIdSync(id)?.withDecryptedMetadata()

    override fun getFavoritePasswords(): Flow<List<PasswordEntry>> =
        inner.getFavoritePasswords().map { list -> list.map { it.withDecryptedMetadata() } }

    override fun getDeletedPasswords(): Flow<List<PasswordEntry>> =
        inner.getDeletedPasswords().map { list -> list.map { it.withDecryptedMetadata() } }

    override suspend fun insertPassword(entry: PasswordEntry) =
        inner.insertPassword(entry.withEncryptedMetadata())

    override suspend fun insertPasswords(entries: List<PasswordEntry>) =
        inner.insertPasswords(entries.map { it.withEncryptedMetadata() })

    override suspend fun updatePassword(entry: PasswordEntry) =
        inner.updatePassword(entry.withEncryptedMetadata())

    override suspend fun deletePassword(entry: PasswordEntry) =
        inner.deletePassword(entry.withEncryptedMetadata())
}

internal class MetadataApiKeyDao(
    private val inner: ApiKeyDao
) : ApiKeyDao by inner {
    override fun getAllApiKeys(): Flow<List<ApiKeyEntry>> =
        inner.getAllApiKeys().map { list -> list.map { it.withDecryptedMetadata() } }

    override suspend fun getActiveApiKeysList(): List<ApiKeyEntry> =
        inner.getActiveApiKeysList().map { it.withDecryptedMetadata() }

    override fun searchApiKeys(query: String): Flow<List<ApiKeyEntry>> =
        inner.getAllApiKeys().map { list ->
            list.map { it.withDecryptedMetadata() }.filter {
                it.serviceName.contains(query, ignoreCase = true)
            }
        }

    override fun getApiKeyById(id: Int): Flow<ApiKeyEntry?> =
        inner.getApiKeyById(id).map { it?.withDecryptedMetadata() }

    override suspend fun getApiKeyByIdSync(id: Int): ApiKeyEntry? =
        inner.getApiKeyByIdSync(id)?.withDecryptedMetadata()

    override fun getFavoriteApiKeys(): Flow<List<ApiKeyEntry>> =
        inner.getFavoriteApiKeys().map { list -> list.map { it.withDecryptedMetadata() } }

    override fun getDeletedApiKeys(): Flow<List<ApiKeyEntry>> =
        inner.getDeletedApiKeys().map { list -> list.map { it.withDecryptedMetadata() } }

    override suspend fun insertApiKey(entry: ApiKeyEntry) =
        inner.insertApiKey(entry.withEncryptedMetadata())

    override suspend fun insertApiKeys(entries: List<ApiKeyEntry>) =
        inner.insertApiKeys(entries.map { it.withEncryptedMetadata() })

    override suspend fun updateApiKey(entry: ApiKeyEntry) =
        inner.updateApiKey(entry.withEncryptedMetadata())

    override suspend fun deleteApiKey(entry: ApiKeyEntry) =
        inner.deleteApiKey(entry.withEncryptedMetadata())
}

internal class MetadataCategoryDao(
    private val inner: CategoryDao
) : CategoryDao by inner {
    override fun getAllCategories(): Flow<List<Category>> =
        inner.getAllCategories().map { list -> list.map { it.withDecryptedMetadata() } }

    override suspend fun getAllCategoriesSync(): List<Category> =
        inner.getAllCategoriesSync().map { it.withDecryptedMetadata() }

    override fun getCategoriesByType(type: String): Flow<List<Category>> =
        inner.getCategoriesByType(type).map { list -> list.map { it.withDecryptedMetadata() } }

    override suspend fun getCategoriesByTypeSync(type: String): List<Category> =
        inner.getCategoriesByTypeSync(type).map { it.withDecryptedMetadata() }

    override suspend fun getCategoryById(id: Int): Category? =
        inner.getCategoryById(id)?.withDecryptedMetadata()

    override suspend fun insertCategory(category: Category): Long =
        inner.insertCategory(category.withEncryptedMetadata())

    override suspend fun insertCategories(categories: List<Category>): List<Long> =
        inner.insertCategories(categories.map { it.withEncryptedMetadata() })

    override suspend fun updateCategory(category: Category) =
        inner.updateCategory(category.withEncryptedMetadata())

    override suspend fun deleteCategory(category: Category) =
        inner.deleteCategory(category.withEncryptedMetadata())
}

internal class MetadataPasskeyDao(
    private val inner: PasskeyDao
) : PasskeyDao by inner {
    override fun getAllPasskeys(): Flow<List<PasskeyEntry>> =
        inner.getAllPasskeys().map { list -> list.map { it.withDecryptedMetadata() } }

    override suspend fun getActivePasskeysList(): List<PasskeyEntry> =
        inner.getActivePasskeysList().map { it.withDecryptedMetadata() }

    override suspend fun getActivePasskeysByRpId(rpId: String): List<PasskeyEntry> =
        inner.getActivePasskeysList()
            .map { it.withDecryptedMetadata() }
            .filter { it.rpId.equals(rpId, ignoreCase = true) }

    override suspend fun getActivePasskeyByCredentialId(credentialId: String): PasskeyEntry? =
        inner.getActivePasskeyByCredentialId(credentialId)?.withDecryptedMetadata()

    override suspend fun getPasskeyByIdSync(id: Int): PasskeyEntry? =
        inner.getPasskeyByIdSync(id)?.withDecryptedMetadata()

    override fun getDeletedPasskeys(): Flow<List<PasskeyEntry>> =
        inner.getDeletedPasskeys().map { list -> list.map { it.withDecryptedMetadata() } }

    override suspend fun insertPasskey(entry: PasskeyEntry): Long =
        inner.insertPasskey(entry.withEncryptedMetadata())

    override suspend fun insertPasskeys(entries: List<PasskeyEntry>) =
        inner.insertPasskeys(entries.map { it.withEncryptedMetadata() })
}
