# Remuneration Batch

## 📋 Descrição

Projeto de processamento em lote (batch) desenvolvido com Spring Batch para remuneração de contas de cartão. O sistema realiza a leitura de dados de pessoas a partir de um arquivo CSV, processa as informações e persiste os resultados em um banco de dados MySQL.

## 🚀 Tecnologias Utilizadas

- **Java 21** - Linguagem de programação
- **Spring Boot 4.0.1** - Framework principal
- **Spring Batch** - Framework para processamento em lote
- **MySQL 5.7** - Banco de dados relacional
- **Gradle** - Gerenciador de dependências e build
- **Docker Compose** - Orquestração de containers

## 🏗️ Arquitetura

O projeto segue a arquitetura padrão do Spring Batch com os seguintes componentes:

### Componentes Principais

- **Reader (FlatFileItemReader)**: Lê dados do arquivo `sample-data.csv` contendo nomes e sobrenomes
- **Processor (PersonItemProcessor)**: Transforma os dados convertendo nomes para maiúsculas
- **Writer (JdbcBatchItemWriter)**: Persiste os dados processados no banco de dados MySQL
- **Listener (JobCompletionNotificationListener)**: Monitora a conclusão do job e valida os resultados

### Configuração de DataSources

O projeto utiliza **dois bancos de dados MySQL** separados:

1. **spring_batch** (porta 3306): Armazena metadados do Spring Batch
2. **app** (porta 3307): Armazena os dados da aplicação (tabela `people`)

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

O arquivo `docker-compose.yml` configura dois containers MySQL:

```yaml
# MySQL para metadados do Spring Batch (porta 3306)
# MySQL para dados da aplicação (porta 3307)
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

- **Chunk Size**: 50 registros por transação
- **Transaction Manager**: Gerenciador de transações do datasource `app`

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
- mysql-connector-j
- spring-boot-starter-webmvc-test (test)
```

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
Para habilitar o conceito de transação no Spring Batch, é necessário configurar um gerenciador de transações específico.

**Solução:**  
Criar um Bean `PlatformTransactionManager` retornando um `DataSourceTransactionManager` e referenciá-lo na configuração do Step:

```java
// DatasourceConfig.java
@Bean
public PlatformTransactionManager transactionManagerApp(@Qualifier("appDS") DataSource dataSource) {
    return new DataSourceTransactionManager(dataSource);
}

// BatchConfiguration.java
@Bean
public Step step(JobRepository jobRepository,
                  FlatFileItemReader<Person> reader, 
                  PersonItemProcessor processor, 
                  JdbcBatchItemWriter<Person> writer) {
    return new StepBuilder("myStep", jobRepository)
            .<Person, Person>chunk(50)
            .transactionManager(transactionManager)  // ✅ Referenciar o transaction manager
            .reader(reader)
            .processor(processor)
            .writer(writer)
            .build();
}
```

---

### 5. Múltiplos DataSources (Spring Batch + Aplicação)

**Problema:**  
Por recomendação, criamos um banco servindo o Spring Batch e outro banco servindo a aplicação. Neste caso, é necessário configurar corretamente os DataSources para cada finalidade.

**Solução:**  
Criar Beans separados para cada DataSource referenciando as configurações no arquivo de propriedades:

```java
@Configuration
public class DatasourceConfig {
    
    @Primary
    @Bean
    @ConfigurationProperties(prefix = "spring.datasource")
    public DataSource springDS() {  // ✅ DataSource para Spring Batch
        return DataSourceBuilder.create().build();
    }
    
    @Bean
    @ConfigurationProperties(prefix = "app.datasource")
    public DataSource appDS() {  // ✅ DataSource para aplicação
        return DataSourceBuilder.create().build();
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

app:
  datasource:
    jdbcUrl: jdbc:mysql://localhost:3307/app?...
    username: appuser
    password: senha123
```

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
