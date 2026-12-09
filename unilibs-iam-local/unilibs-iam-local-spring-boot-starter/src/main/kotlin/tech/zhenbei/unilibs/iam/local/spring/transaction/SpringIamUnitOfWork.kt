package tech.zhenbei.unilibs.iam.local.spring.transaction

import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork
import java.util.function.Supplier

/**
 * REQUIRED transaction joins the application's database transaction and propagates rollback.
 * */
class SpringIamUnitOfWork(manager: PlatformTransactionManager) : IamUnitOfWork {
    private val transactions = TransactionTemplate(manager)

    @Suppress("UNCHECKED_CAST")
    override fun <T> execute(command: Supplier<T>): T = transactions.execute { command.get() } as T
}
