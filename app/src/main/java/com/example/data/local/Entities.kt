package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "wallets",
    indices = [Index(value = ["demoIdentifier"], unique = true)]
)
data class WalletEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val demoIdentifier: String,
    val category: String,
    val isEnabled: Boolean = true,
    val totalReceivedSats: Long = 0L,
    val allocationCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(tableName = "distributions")
data class DistributionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val referenceCode: String,
    val createdAtMillis: Long,
    val methodName: String,
    val ruleTypeName: String? = null,
    val statusName: String,
    val sourceBalanceBeforeSats: Long,
    val requestedAmountSats: Long,
    val totalAllocatedSats: Long,
    val unallocatedRemainderSats: Long,
    val simulatedFeeSats: Long,
    val estimatedVBytes: Int,
    val remainingBalanceAfterSats: Long,
    val destinationCount: Int,
    val scheduleSummary: String? = null,
    val notes: String = ""
)

@Entity(
    tableName = "allocations",
    foreignKeys = [
        ForeignKey(
            entity = DistributionEntity::class,
            parentColumns = ["id"],
            childColumns = ["distributionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("distributionId"), Index("walletId")]
)
data class AllocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val distributionId: Long,
    val walletId: Long,
    val walletName: String,
    val demoIdentifier: String,
    val amountSats: Long,
    val percentageBps: Int
)

data class DistributionWithAllocations(
    @Embedded val distribution: DistributionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "distributionId"
    )
    val allocations: List<AllocationEntity>
)
