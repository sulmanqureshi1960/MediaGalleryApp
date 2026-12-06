package com.example.mediagallery.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.mediagallery.local.entity.UserEntity

@Dao
interface UserDao {

    // Register a new user
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    // Find user using username OR email for login
    @Query("""
        SELECT * FROM users
        WHERE username = :identifier COLLATE NOCASE
        OR email = :identifier COLLATE NOCASE
        LIMIT 1
    """)
    suspend fun getUserByUsernameOrEmail(identifier: String): UserEntity?

    // Check whether username already exists
    @Query("""
        SELECT * FROM users
        WHERE username = :username COLLATE NOCASE
        LIMIT 1
    """)
    suspend fun getUserByUsername(username: String): UserEntity?

    // Check whether email already exists
    @Query("""
        SELECT * FROM users
        WHERE email = :email COLLATE NOCASE
        LIMIT 1
    """)
    suspend fun getUserByEmail(email: String): UserEntity?
}
