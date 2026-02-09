package elo.remuneration_batch;

import com.atomikos.icatch.jta.UserTransactionImp;
import com.atomikos.icatch.jta.UserTransactionManager;
import com.atomikos.jdbc.AtomikosDataSourceBean;
import com.mysql.cj.jdbc.MysqlXADataSource;
import jakarta.transaction.TransactionManager;
import jakarta.transaction.UserTransaction;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.jta.JtaTransactionManager;

import javax.sql.DataSource;
import javax.sql.XADataSource;

@Configuration
public class DatasourceConfig {

    @Primary
    @Bean
    @ConfigurationProperties(prefix = "spring.datasource")
    public DataSource springDS() {
        return DataSourceBuilder.create().build();
    }

    @Bean
    @ConfigurationProperties(prefix = "app1.datasource")
    public DataSourceProperties app1Props() {
        return new DataSourceProperties();
    }

    // AtomikosDataSourceBean é a biblioteca que ira orquestrar o 2 Phase Commits
    // DataSourceProperties injetando as propriedades do banco app1
    @Bean
    public DataSource app1DS(@Qualifier("app1Props") DataSourceProperties app1Props) {
        XADataSource xaDataSource = createXaDataSource(app1Props);
        AtomikosDataSourceBean bean = new AtomikosDataSourceBean();
        bean.setXaDataSource(xaDataSource);
        bean.setUniqueResourceName("xaApp1");
        return bean;
    }

    @Bean
    @ConfigurationProperties(prefix = "app2.datasource")
    public DataSourceProperties app2Props() {
        return new DataSourceProperties();
    }

    // AtomikosDataSourceBean é a biblioteca que ira orquestrar o 2 Phase Commits
    // DataSourceProperties injetando as propriedades do banco app1
    @Bean
    public DataSource app2DS(@Qualifier("app2Props") DataSourceProperties app2Props) {
        XADataSource xaDataSource = createXaDataSource(app2Props);
        AtomikosDataSourceBean bean = new AtomikosDataSourceBean();
        bean.setXaDataSource(xaDataSource);
        bean.setUniqueResourceName("xaApp2");
        return bean;
    }

//    @Bean
//    public PlatformTransactionManager transactionManagerApp(@Qualifier("app1DS") DataSource dataSource) {
//        return new DataSourceTransactionManager(dataSource);
//    }

        @Bean(name = "appJdbcTemplate")
    public JdbcTemplate appJdbcTemplate(@Qualifier("app1DS") DataSource app1DS) {
        return new JdbcTemplate(app1DS);
    }

    // cria XADataSource para falar na lingua do 2 Phase Commits
    private XADataSource createXaDataSource(DataSourceProperties dsProps) {
        MysqlXADataSource xaDataSource = new MysqlXADataSource();
        xaDataSource.setURL(dsProps.getUrl());
        xaDataSource.setUser(dsProps.getUsername());
        xaDataSource.setPassword(dsProps.getPassword());
        return xaDataSource;
    }

    @Bean
    public UserTransaction userTransaction() {
        return new UserTransactionImp(); // retorna como interface
    }

    @Bean(initMethod = "init", destroyMethod = "close")
    public UserTransactionManager transactionManager() {
        return new UserTransactionManager(); // implementa TransactionManager
    }

    @Primary
    @Bean(name = "transactionManagerJta")
    public PlatformTransactionManager transactionManagerJta(UserTransaction userTransaction, TransactionManager transactionManager) {
        JtaTransactionManager jtaTransactionManager = new JtaTransactionManager(userTransaction, transactionManager);
        jtaTransactionManager.setAllowCustomIsolationLevels(true); // habilita
        return jtaTransactionManager;
    }
}
