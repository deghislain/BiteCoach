package com.bitecoach.data.repository

import com.bitecoach.data.local.dao.FamilyMemberDao
import com.bitecoach.data.local.dao.UserDao
import com.bitecoach.data.local.mapper.toDomain
import com.bitecoach.data.local.mapper.toEntity
import com.bitecoach.domain.model.User
import com.bitecoach.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor(
    private val userDao: UserDao,
    private val familyMemberDao: FamilyMemberDao,
) : UserRepository {

    override suspend fun saveUser(user: User) {
        userDao.upsert(user.toEntity())
        familyMemberDao.deleteAll(user.id)
        familyMemberDao.upsertAll(user.familyMembers.map { it.toEntity() })
    }

    override fun getUser(userId: String): Flow<User?> =
        combine(
            userDao.observeUser(userId),
            familyMemberDao.observe(userId),
        ) { userEntity, members ->
            userEntity?.toDomain(members)
        }

    override suspend fun deleteUser(userId: String) {
        userDao.delete(userId)
    }
}
