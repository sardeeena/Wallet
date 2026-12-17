package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallets ORDER BY isEnabled DESC, id ASC")
    fun observeAllWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets ORDER BY id ASC")
    suspend fun getAllWalletsOnce(): List<WalletEntity>

    @Query("SELECT * FROM wallets WHERE id = :walletId")
    suspend fun getWalletById(walletId: Long): WalletEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWallet(wallet: WalletEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(wallets: List<WalletEntity>): List<Long>

    @Update
    suspend fun updateWallet(wallet: WalletEntity)

    @Query("DELETE FROM wallets WHERE id = :walletId")
    suspend fun deleteWalletById(walletId: Long)

    @Query("UPDATE wallets SET totalReceivedSats = 0, allocationCount = 0")
    suspend fun resetAllWalletStats()

    @Query("UPDATE wallets SET totalReceivedSats = totalReceivedSats + :addedSats, allocationCount = allocationCount + 1 WHERE id = :walletId")
    suspend fun incrementWalletStats(walletId: Long, addedSats: Long)

    @Query("DELETE FROM wallets")
    suspend fun deleteAllWallets()
}

@Dao
interface DistributionDao {
    @Transaction
    @Query("SELECT * FROM distributions ORDER BY createdAtMillis DESC, id DESC")
    fun observeAllDistributions(): Flow<List<DistributionWithAllocations>>

    @Transaction
    @Query("SELECT * FROM distributions WHERE id = :distributionId")
    fun observeDistributionById(distributionId: Long): Flow<DistributionWithAllocations?>

    @Query("SELECT * FROM allocations WHERE walletId = :walletId ORDER BY id DESC")
    fun observeAllocationsForWallet(walletId: Long): Flow<List<AllocationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDistribution(distribution: DistributionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllocations(allocations: List<AllocationEntity>)

    @Query("UPDATE distributions SET statusName = :statusName WHERE id = :distributionId")
    suspend fun updateDistributionStatus(distributionId: Long, statusName: String)

    @Query("DELETE FROM distributions")
    suspend fun deleteAllDistributions()

    @Query("DELETE FROM allocations")
    suspend fun deleteAllAllocations()

    @Transaction
    suspend fun recordDistributionWithAllocations(
        distribution: DistributionEntity,
        allocations: List<AllocationEntity>
    ): Long {
        val distId = insertDistribution(distribution)
        val linkedAllocations = allocations.map { it.copy(distributionId = distId) }
        insertAllocations(linkedAllocations)
        return distId
    }
}
