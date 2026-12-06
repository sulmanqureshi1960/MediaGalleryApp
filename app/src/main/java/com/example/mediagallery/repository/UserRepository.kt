package com.example.mediagallery.repository

import com.example.mediagallery.local.dao.UserDao
import com.example.mediagallery.local.entity.UserEntity
import com.example.mediagallery.security.PasswordHasher

class UserRepository(
    private val userDao: UserDao
) {

    // Register a new user
    suspend fun registerUser(
        username: String,
        email: String,
        password: String
    ): Result<Unit> {

        return try {

            if (userDao.getUserByUsername(username) != null) {
                return Result.failure(
                    Exception("Username already exists")
                )
            }

            if (userDao.getUserByEmail(email) != null) {
                return Result.failure(
                    Exception("Email already exists")
                )
            }

            val salt = PasswordHasher.generateSalt()

            val passwordHash = PasswordHasher.hashPassword(
                password,
                salt
            )

            val user = UserEntity(
                username = username,
                email = email,
                passwordHash = passwordHash,
                passwordSalt = salt
            )

            userDao.insertUser(user)

            Result.success(Unit)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Login using username or email
    suspend fun loginUser(
        identifier: String,
        password: String
    ): Result<UserEntity> {

        return try {

            val user = userDao.getUserByUsernameOrEmail(identifier)
                ?: return Result.failure(
                    Exception("User not found")
                )

            val isPasswordCorrect = PasswordHasher.verifyPassword(
                password,
                user.passwordSalt,
                user.passwordHash
            )

            if (isPasswordCorrect) {
                Result.success(user)
            } else {
                Result.failure(
                    Exception("Incorrect password")
                )
            }

        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
