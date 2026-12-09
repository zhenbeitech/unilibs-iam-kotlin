package tech.zhenbei.unilibs.iam.transaction

import java.util.function.Supplier

/** Executes one IAM command within the host-selected storage transaction. */
interface IamUnitOfWork {
    fun <T> execute(command: Supplier<T>): T

    companion object {
        /** Only for explicitly non-persistent implementations and tests. */
        @JvmField
        val DIRECT: IamUnitOfWork = object : IamUnitOfWork {
            override fun <T> execute(command: Supplier<T>): T = command.get()
        }
    }
}
