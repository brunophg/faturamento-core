# Faturamento-Core API

API REST para gestão de faturamento: cadastro de empresas, catálogo de produtos e emissão de notas fiscais. O sistema aplica regras de negócio financeiras (cálculo automático de 23% de impostos simulados e valor líquido) e protege os dados: o preço de cada item vem sempre do banco, nunca do cliente.

## 🛠️ Tecnologias

* **Linguagem:** Java 21
* **Framework:** Spring Boot 4.1
* **Banco de Dados:** PostgreSQL
* **ORM:** Spring Data JPA / Hibernate
* **Segurança:** Spring Security com autenticação via token JWT (validade de 2 horas)
* **Documentação:** Swagger / Springdoc OpenAPI (v2.8.0)
* **Build:** Maven (Maven Wrapper incluso)
* **Qualidade:** JUnit 5 e Mockito para testes unitários

## ⚙️ Pré-requisitos

* Java Development Kit (JDK) 21
* PostgreSQL rodando localmente ou via container Docker, com um banco criado (por exemplo `faturamento_db`)

Não é necessário instalar o Maven: use o `./mvnw` do projeto.

## 🚀 Instalação e Execução

**1. Clone o repositório**

```bash
git clone https://github.com/seu-usuario/faturamento-core.git
cd faturamento-core
```

**2. Configure o ambiente**

Crie um arquivo `.env` na raiz do projeto (ele já está no `.gitignore`, nunca o commite):

```
DB_URL=jdbc:postgresql://localhost:5432/faturamento_db
DB_USERNAME=seu_usuario
DB_PASSWORD=sua_senha
JWT_SECRET=um_segredo_longo_e_aleatorio
```

O `application.properties` carrega esse arquivo automaticamente (`spring.config.import`), então a aplicação precisa ser iniciada a partir da raiz do projeto. As tabelas são criadas pelo Hibernate na primeira execução.

**3. Execute**

```bash
./mvnw spring-boot:run
```

A API sobe em `http://localhost:8080/api`.

## 📖 Uso e Endpoints

A documentação interativa fica em `http://localhost:8080/api/swagger-ui/index.html`.

**Como autenticar no Swagger:**

1. `POST /auth/register` com `{"login": "...", "senha": "..."}` para criar um usuário.
2. `POST /auth/login` com o mesmo corpo. A resposta traz o token JWT.
3. Clique em **Authorize** no topo da página e cole o token (sem o prefixo `Bearer`).

**Endpoints:**

| Recurso | Método e rota | Descrição |
|---|---|---|
| Auth | `POST /auth/register` | Cria um usuário (público) |
| Auth | `POST /auth/login` | Devolve o token JWT (público) |
| Empresas | `GET /empresas`, `GET /empresas/{id}` | Lista (paginada, só ativas) e busca por id |
| Empresas | `POST /empresas`, `PUT /empresas/{id}` | Cria e atualiza |
| Empresas | `DELETE /empresas/{id}` | Inativa a empresa (exclusão lógica) |
| Produtos | `GET /produtos`, `GET /produtos/{id}`, `GET /produtos/codigo/{codigo}` | Lista (paginada, só ativos), busca por id e por código |
| Produtos | `POST /produtos`, `PUT /produtos/{id}` | Cria e atualiza |
| Produtos | `DELETE /produtos/{id}`, `PATCH /produtos/{id}/reativar` | Inativa e reativa |
| Notas | `POST /notas` | Emite uma nota fiscal (nasce `PROCESSANDO`) |
| Notas | `GET /notas/empresa/{empresaId}` | Lista as notas de uma empresa (paginada) |
| Notas | `PATCH /notas/{id}/emitir` | Conclui a emissão (`PROCESSANDO` → `EMITIDA`) |
| Notas | `PATCH /notas/{id}/cancelar` | Cancela a nota (`CANCELADA`) |

**Emissão de notas fiscais:** a requisição informa a empresa, o número da nota e a lista de itens (id do produto e quantidade). A API:

* busca a empresa e cada produto **ativos** no banco, usando o preço real do produto e ignorando qualquer valor unitário enviado pelo cliente;
* valida o CNPJ da empresa (14 dígitos, sem máscara);
* impede número de nota duplicado para a mesma empresa;
* calcula 23% de impostos por item e soma o valor líquido total.

**Códigos de resposta de erro** (corpo no formato `timestamp`, `status`, `error`, `message`, `path`):

| Código | Quando |
|---|---|
| 400 | Dados inválidos ou regra de negócio violada (ex.: CNPJ inválido) |
| 401 | Requisição sem token, ou com token inválido ou expirado |
| 404 | Empresa, produto ou nota não encontrados |
| 409 | Conflito: CNPJ, código de produto ou número de nota duplicados; transição de status não permitida (ex.: cancelar uma nota já cancelada) |

## ✅ Testes

Os testes unitários cobrem os services (`NotaFiscalService`, `ProdutoService`, `EmpresaService`, `TokenService` e `AuthService`) com Mockito, sem banco de dados:

```bash
./mvnw test -Dtest="*ServiceTest"
```

O teste `FaturamentoCoreApplicationTests` sobe a aplicação inteira e exige um PostgreSQL acessível; por isso `./mvnw test` sem filtro só passa com o banco configurado.

## 🧭 Estrutura do projeto

```
api/        controllers REST e tratamento centralizado de erros
domain/     regras de negócio: services, entidades, repositórios, DTOs, exceções e configuração de segurança
```
