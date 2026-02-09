# Remuneration Batch

## 📋 Descrição

Projeto de processamento em lote (batch) desenvolvido com Spring Batch para remuneração de contas de cartão. O sistema realiza a leitura de dados de pessoas a partir de um arquivo CSV, processa as informações e persiste os resultados **simultaneamente em múltiplos bancos de dados MySQL** utilizando **transações distribuídas (XA) com 2-Phase Commit** gerenciadas pelo **Atomikos**.

## 🚀 Tecnologias Utilizadas

- **Java 21** - Linguagem de programação
- **Spring Boot 4.0.1** - Framework principal
- **Spring Batch** - Framework para processamento em lote
- **Atomikos 6.0.0** - Gerenciador de transações distribuídas (JTA/XA)
- **MySQL 5.7** - Banco de dados relacional (3 instâncias)
- **JTA (Java Transaction API)** - API para transações distribuídas
- **XA Protocol** - Protocolo de 2-Phase Commit
- **Gradle** - Gerenciador de dependências e build
- **Docker Compose** - Orquestração de containers

## 🏗️ Arquitetura

O projeto segue a arquitetura padrão do Spring Batch com os seguintes componentes:

### Componentes Principais

- **Reader (FlatFileItemReader)**: Lê dados do arquivo `sample-data.csv` contendo nomes e sobrenomes
- **Processor (PersonItemProcessor)**: Transforma os dados convertendo nomes para maiúsculas
- **Writer (CompositeItemWriter)**: Orquestra a escrita simultânea em múltiplos bancos de dados
  - **writerApp1**: Persiste dados no banco `app1`
  - **writerApp2**: Persiste dados no banco `app2`
- **Listener (JobCompletionNotificationListener)**: Monitora a conclusão do job e valida os resultados

### Transações Distribuídas (XA)

O projeto implementa **transações distribuídas** usando o protocolo **XA (eXtended Architecture)** com **2-Phase Commit (2PC)**:

- **Atomikos**: Gerenciador de transações JTA que coordena o 2PC entre múltiplos recursos
- **XADataSource**: DataSource compatível com XA para cada banco de dados MySQL
- **JtaTransactionManager**: Gerenciador de transações Spring que integra com JTA
- **2-Phase Commit**: Garante atomicidade ACID entre múltiplos bancos de dados

**Benefícios:**
- ✅ **Atomicidade garantida**: Ou todos os bancos confirmam (commit) ou todos revertem (rollback)
- ✅ **Consistência entre bancos**: Dados sempre sincronizados entre app1 e app2
- ✅ **Resiliência a falhas**: Recuperação automática de transações pendentes

### Configuração de DataSources

O projeto utiliza **três bancos de dados MySQL** separados:

1. **spring_batch** (porta 3306): Armazena metadados do Spring Batch
2. **app1** (porta 3307): Primeiro banco de dados da aplicação (tabela `people`)
3. **app2** (porta 3308): Segundo banco de dados da aplicação (tabela `people`)

**Arquitetura de Transações:**
- O banco `spring_batch` usa transação local padrão (não-XA)
- Os bancos `app1` e `app2` usam **XADataSource** gerenciados pelo **Atomikos**
- Todas as escritas nos bancos de aplicação são coordenadas por **2-Phase Commit**

## 📦 Estrutura do Projeto

```
remuneration-batch/
├── src/
│   ├── main/
│   │   ├── java/elo/remuneration_batch/
│   │   │   ├── BatchConfiguration.java          # Configuração do job batch
│   │   │   ├── DatasourceConfig.java            # Configuração dos datasources
│   │   │   ├── JobCompletionNotificationListener.java  # Listener de conclusão
│   │   │   ├── Person.java                      # Modelo de dados (Record)
│   │   │   ├── PersonItemProcessor.java         # Processador de itens
│   │   │   └── RemunerationBatchApplication.java # Classe principal
│   │   └── resources/
│   │       ├── application.yaml                 # Configurações da aplicação
│   │       └── sample-data.csv                  # Arquivo de dados (1000+ registros)
│   └── test/
├── docker-compose.yml                           # Configuração dos containers MySQL
├── build.gradle                                 # Configuração do Gradle
└── README.md
```

## 🔧 Configuração

### Pré-requisitos

- Java 21 ou superior
- Docker e Docker Compose
- Gradle (ou usar o wrapper incluído)

### Configuração dos Bancos de Dados

O arquivo `docker-compose.yml` configura três containers MySQL:

```yaml
# MySQL para metadados do Spring Batch (porta 3306)
# MySQL app1 para dados da aplicação (porta 3307)
# MySQL app2 para dados da aplicação (porta 3308)
```

**Credenciais padrão:**
- Usuário: `appuser`
- Senha: `senha123`
- Root password: `root123`

## 🚀 Como Executar

### 1. Iniciar os containers MySQL

```bash
docker-compose up -d
```

### 2. Executar a aplicação

**Usando Gradle Wrapper (Windows):**
```bash
.\gradlew bootRun
```

**Usando Gradle Wrapper (Linux/Mac):**
```bash
./gradlew bootRun
```

### 3. Build do projeto

```bash
.\gradlew build
```

## 📊 Funcionamento do Batch

1. **Leitura**: O sistema lê o arquivo `sample-data.csv` contendo 1000+ registros de pessoas
2. **Processamento**: Cada registro é processado convertendo nomes para maiúsculas
3. **Escrita**: Os dados processados são inseridos na tabela `people` do banco `app`
4. **Validação**: Ao final, o listener consulta e exibe todos os registros inseridos

### Configuração do Step

- **Chunk Size**: 50 registros por transação distribuída
- **Transaction Manager**: `JtaTransactionManager` (Atomikos) para coordenar transações XA
- **Writer Strategy**: `CompositeItemWriter` para escrita simultânea em múltiplos bancos
- **Commit Protocol**: 2-Phase Commit (2PC) garantindo atomicidade entre app1 e app2

## 📝 Modelo de Dados

### Person (Record)

```java
public record Person(String firstName, String lastName) {}
```

### Tabela: people

```sql
CREATE TABLE people (
    first_name VARCHAR(255),
    last_name VARCHAR(255)
);
```

## 🔍 Logs e Monitoramento

O sistema registra logs detalhados durante o processamento:

- Conversão de cada registro (antes e depois)
- Status de conclusão do job
- Listagem de todos os registros inseridos no banco

## 🛠️ Dependências Principais

```gradle
- spring-boot-starter-batch
- spring-boot-starter-batch-jdbc
- mysql-connector-j (com suporte a XA)
- transactions-spring-boot3-starter:6.0.0 (Atomikos)
- spring-boot-starter-webmvc-test (test)
```

### Atomikos - Gerenciador de Transações Distribuídas

O **Atomikos** é uma implementação open-source de **JTA (Java Transaction API)** que fornece:

- **Transaction Manager**: Coordena transações distribuídas entre múltiplos recursos
- **2-Phase Commit Protocol**: Implementa o protocolo XA/Open para garantir ACID
- **Recovery Manager**: Recupera transações pendentes após falhas
- **Resource Management**: Gerencia pools de conexões XA para cada datasource

## ⚠️ Trade-offs e Soluções

### 1. Inicialização do Schema do Spring Batch

**Problema:**  
O Spring Batch requer a criação das tabelas de metadados definidas no arquivo `schema-mysql.sql`.

**Solução:**  
Configurar a propriedade `spring.batch.jdbc.initialize-schema: always` no arquivo `application.yaml` para que o Spring Batch crie automaticamente as tabelas necessárias na primeira execução.

```yaml
spring:
  batch:
    jdbc:
      initialize-schema: always
```

---

### 2. Reexecução do Job com Mesmos Parâmetros

**Problema:**  
```
A job instance already exists and is complete for identifying parameters={}.  
If you want to run this job again, change the parameters.
```

Este erro ocorre quando tentamos reexecutar um Job com os mesmos parâmetros de uma execução anterior já concluída.

**Solução:**  
Configurar um **incrementador** no bean do Job para gerar parâmetros únicos a cada execução:

```java
@Bean
public Job job(JobRepository jobRepository, Step step, JobCompletionNotificationListener listener) {
    return new JobBuilder("myJob", jobRepository)
            .listener(listener)
            .start(step)
            .incrementer(new RunIdIncrementer())  // ✅ Adicionar incrementador
            .build();
}
```

---

### 3. Erro de Incremento de Sequência

**Problema:**  
```
Could not increment ID for BATCH_JOB_INSTANCE_SEQ sequence table
```

Este erro é lançado ao tentar executar o Job novamente quando um registro sequencial não é inserido corretamente na tabela `BATCH_JOB_INSTANCE_SEQ`. Pode ocorrer quando:
- O script `schema-mysql.sql` apresentou algum erro
- O último processo de Job travou

**Solução:**  
Verificar e finalizar processos travados no MySQL:

```sql
-- Verificar processos em execução
SHOW PROCESSLIST;

-- Finalizar processo travado
KILL <ID>;
```

Após finalizar os processos, reiniciar a aplicação.

---

### 4. Configuração de Transações

**Problema:**  
A transação não considera a definição de chunks quando usando transações locais simples.

**Solução:**  
Para habilitar transações distribuídas entre múltiplos bancos de dados, é necessário configurar o **Atomikos** como gerenciador JTA.

**Configuração com Atomikos (Transações Distribuídas - XA):**

```java
// DatasourceConfig.java

// 1. Criar XADataSource para cada banco
private XADataSource createXaDataSource(DataSourceProperties dsProps) {
    MysqlXADataSource xaDataSource = new MysqlXADataSource();
    xaDataSource.setURL(dsProps.getUrl());
    xaDataSource.setUser(dsProps.getUsername());
    xaDataSource.setPassword(dsProps.getPassword());
    return xaDataSource;
}

// 2. Configurar AtomikosDataSourceBean para cada banco
@Bean
public DataSource app1DS(@Qualifier("app1Props") DataSourceProperties app1Props) {
    XADataSource xaDataSource = createXaDataSource(app1Props);
    AtomikosDataSourceBean bean = new AtomikosDataSourceBean();
    bean.setXaDataSource(xaDataSource);
    bean.setUniqueResourceName("xaApp1");  // ✅ Nome único para o recurso XA
    return bean;
}

// 3. Configurar UserTransaction e TransactionManager
@Bean
public UserTransaction userTransaction() {
    return new UserTransactionImp();
}

@Bean(initMethod = "init", destroyMethod = "close")
public UserTransactionManager transactionManager() {
    return new UserTransactionManager();
}

// 4. Configurar JtaTransactionManager
@Primary
@Bean(name = "transactionManagerJta")
public PlatformTransactionManager transactionManagerJta(
        UserTransaction userTransaction, 
        TransactionManager transactionManager) {
    JtaTransactionManager jtaTransactionManager = 
        new JtaTransactionManager(userTransaction, transactionManager);
    jtaTransactionManager.setAllowCustomIsolationLevels(true);
    return jtaTransactionManager;
}

// BatchConfiguration.java
@Bean
public Step step(JobRepository jobRepository,
                  ItemReader<Person> reader, 
                  PersonItemProcessor processor, 
                  @Qualifier("writer") ItemWriter<Person> writer) {
    return new StepBuilder("myStep", jobRepository)
            .<Person, Person>chunk(50)
            .transactionManager(transactionManager)  // ✅ JtaTransactionManager (Atomikos)
            .reader(reader)
            .processor(processor)
            .writer(writer)  // ✅ CompositeItemWriter para múltiplos bancos
            .build();
}

// 5. Configurar CompositeItemWriter para escrever em múltiplos bancos
@Bean
public ItemWriter<Person> writer(
        @Qualifier("writerApp1") ItemWriter<Person> writerApp1,
        @Qualifier("writerApp2") ItemWriter<Person> writerApp2) {
    return new CompositeItemWriterBuilder<Person>()
            .delegates(List.of(writerApp1, writerApp2))  // ✅ Escrita simultânea
            .build();
}
```

**Como funciona o 2-Phase Commit:**

1. **Fase 1 - Prepare**: Atomikos pergunta a cada banco se pode fazer commit
   - app1: "Pode fazer commit?" → "Sim, preparado!"
   - app2: "Pode fazer commit?" → "Sim, preparado!"

2. **Fase 2 - Commit/Rollback**: Se todos responderam "sim", faz commit em todos
   - Se algum falhar na Fase 1, faz rollback em todos
   - Garante atomicidade: **tudo ou nada**

---

### 5. Múltiplos DataSources com Transações Distribuídas

**Problema:**  
Por recomendação, criamos um banco servindo o Spring Batch e múltiplos bancos servindo a aplicação. Para garantir consistência entre os bancos de aplicação, é necessário usar **transações distribuídas (XA)**.

**Solução:**  
Criar **XADataSource** para cada banco de aplicação usando **AtomikosDataSourceBean**:

```java
@Configuration
public class DatasourceConfig {
    
    // DataSource padrão para Spring Batch (não-XA)
    @Primary
    @Bean
    @ConfigurationProperties(prefix = "spring.datasource")
    public DataSource springDS() {
        return DataSourceBuilder.create().build();
    }
    
    // XADataSource para app1 (com Atomikos)
    @Bean
    @ConfigurationProperties(prefix = "app1.datasource")
    public DataSourceProperties app1Props() {
        return new DataSourceProperties();
    }
    
    @Bean
    public DataSource app1DS(@Qualifier("app1Props") DataSourceProperties app1Props) {
        XADataSource xaDataSource = createXaDataSource(app1Props);
        AtomikosDataSourceBean bean = new AtomikosDataSourceBean();
        bean.setXaDataSource(xaDataSource);  // ✅ XADataSource para 2PC
        bean.setUniqueResourceName("xaApp1");  // ✅ Identificador único
        return bean;
    }
    
    // XADataSource para app2 (com Atomikos)
    @Bean
    @ConfigurationProperties(prefix = "app2.datasource")
    public DataSourceProperties app2Props() {
        return new DataSourceProperties();
    }
    
    @Bean
    public DataSource app2DS(@Qualifier("app2Props") DataSourceProperties app2Props) {
        XADataSource xaDataSource = createXaDataSource(app2Props);
        AtomikosDataSourceBean bean = new AtomikosDataSourceBean();
        bean.setXaDataSource(xaDataSource);  // ✅ XADataSource para 2PC
        bean.setUniqueResourceName("xaApp2");  // ✅ Identificador único
        return bean;
    }
    
    // Método auxiliar para criar MysqlXADataSource
    private XADataSource createXaDataSource(DataSourceProperties dsProps) {
        MysqlXADataSource xaDataSource = new MysqlXADataSource();
        xaDataSource.setURL(dsProps.getUrl());
        xaDataSource.setUser(dsProps.getUsername());
        xaDataSource.setPassword(dsProps.getPassword());
        return xaDataSource;  // ✅ Compatível com protocolo XA
    }
}
```

**application.yaml:**
```yaml
spring:
  datasource:
    jdbcUrl: jdbc:mysql://localhost:3306/spring_batch?...
    username: appuser
    password: senha123

app1:
  datasource:
    url: jdbc:mysql://localhost:3307/app1?...  # ✅ Primeiro banco XA
    username: appuser
    password: senha123

app2:
  datasource:
    url: jdbc:mysql://localhost:3308/app2?...  # ✅ Segundo banco XA
    username: appuser
    password: senha123
```

**Diferenças importantes:**
- **spring.datasource**: Usa `jdbcUrl` (DataSource padrão)
- **app1/app2.datasource**: Usa `url` (XADataSource)
- **AtomikosDataSourceBean**: Wrapper que adiciona capacidades XA ao DataSource

---

### 6. JdbcTemplate para Listener Específico

**Problema:**  
É necessário criar um Bean do `JdbcTemplate` para definir o DataSource específico que a classe `JobCompletionNotificationListener` irá utilizar ao término da execução do Job.

**Solução:**  
Criar um Bean `JdbcTemplate` qualificado e injetá-lo no Listener:

```java
// DatasourceConfig.java
@Bean(name = "appJdbcTemplate")
public JdbcTemplate appJdbcTemplate(@Qualifier("appDS") DataSource appDS) {
    return new JdbcTemplate(appDS);  // ✅ JdbcTemplate para o banco da aplicação
}

// JobCompletionNotificationListener.java
@Component
public class JobCompletionNotificationListener implements JobExecutionListener {
    
    private final JdbcTemplate jdbcTemplate;
    
    public JobCompletionNotificationListener(@Qualifier("appJdbcTemplate") JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;  // ✅ Injetar o JdbcTemplate correto
    }
    
    @Override
    public void afterJob(JobExecution jobExecution) {
        if (jobExecution.getStatus() == BatchStatus.COMPLETED) {
            jdbcTemplate
                .query("SELECT first_name, last_name FROM people", new DataClassRowMapper<>(Person.class))
                .forEach(person -> log.info("Found <{}> in the database.", person));
        }
    }
}
```

---

## 📌 Observações

- A aplicação executa o job e encerra automaticamente após a conclusão (`System.exit`)
- O schema do Spring Batch é inicializado automaticamente (`initialize-schema: always`)
- O Hibernate está configurado para atualizar o schema automaticamente (`ddl-auto: update`)
- SQL queries são exibidas no console (`show-sql: true`)

## 👥 Autor

**Grupo**: elo  
**Versão**: 0.0.1-SNAPSHOT

## 📄 Licença

Este projeto é um exemplo educacional de processamento em lote com Spring Batch.
