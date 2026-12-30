# Omnibus API

Uma API RESTful de e-commerce para quadrinhos, construída com foco em arquitetura de nível de
produção, boas práticas de engenharia de software e um pipeline reproduzível de qualidade de código.

> Projeto de portfólio desenvolvido por [Gabriel Leão](https://github.com/).

---

## Status atual do projeto

Este projeto está em desenvolvimento incremental, documentado publicamente como parte do meu processo
de aprendizado. A base (modelagem de dados, migrations, configuração de ambientes, CI, arquitetura
hexagonal e pipeline de qualidade) já está estruturada. O fluxo de **cadastro e autenticação de
`Customer`** está completo e testado de ponta a ponta (domínio, persistência, validação, JWT,
notificações por e-mail e testes unitários). O fluxo de `Staff` também está implementado: um
administrador cadastra o colaborador, que recebe um link de ativação de uso único por e-mail e
escolhe a própria senha (veja
[Contas de Staff](#contas-de-staff-cadastro-administrativo-e-ativação-por-link)). Alteração de
e-mail e refresh tokens ainda estão pendentes (veja o [Roadmap](#roadmap)).

---

## Stack tecnológica

| Categoria               | Tecnologia                                                          |
|-------------------------|---------------------------------------------------------------------|
| Linguagem               | Java 21                                                             |
| Framework               | Spring Boot 4.0.7                                                   |
| Persistência            | Spring Data JPA + Hibernate                                         |
| Banco de dados          | PostgreSQL 17 (via Docker Compose)                                  |
| Cache / Rate Limiting   | Redis 7 (via Docker Compose)                                        |
| Migrations              | Flyway                                                              |
| Segurança               | Spring Security + JWT (JJWT)                                        |
| Modularidade            | Spring Modulith (2.1.1)                                             |
| E-mail                  | Spring Mail + Thymeleaf (templates HTML), Mailtrap em dev           |
| Documentação da API     | SpringDoc OpenAPI (Swagger UI)                                      |
| Mapeamento DTO ↔ Entity | MapStruct                                                           |
| Boilerplate             | Lombok                                                              |
| Build                   | Maven                                                               |
| Qualidade de código     | Checkstyle (Google Style) + Spotless                                |
| CI                      | GitHub Actions (build, testes, Checkstyle e Spotless em push/PR)    |
| Testes                  | JUnit 5 + Mockito + AssertJ + Testcontainers                        |

---

## Documentação da API (OpenAPI / Swagger UI)

Com a aplicação em execução, a documentação interativa fica disponível em:

| Recurso                        | URL                                                                              |
|--------------------------------|----------------------------------------------------------------------------------|
| Swagger UI                     | [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)   |
| Especificação OpenAPI (JSON)   | [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)           |
| Especificação OpenAPI (YAML)   | [http://localhost:8080/v3/api-docs.yaml](http://localhost:8080/v3/api-docs.yaml) |

A especificação documenta os endpoints disponíveis, DTOs de requisição e resposta, exemplos de
payload, regras de validação e o formato padronizado de erro. Os endpoints protegidos declaram o
esquema `bearerAuth` (JWT) e exibem o ícone de cadeado na interface.

Para testar uma rota protegida no Swagger UI:

1. Execute `POST /auth/login` e copie o campo `accessToken` da resposta.
2. Clique em **Authorize**.
3. Informe o token JWT no esquema `bearerAuth`.
4. Execute a rota protegida. O Swagger UI enviará automaticamente o cabeçalho
   `Authorization: Bearer <token>`.

O endpoint `POST /password-reset/confirm` exige o token temporário retornado por
`POST /password-reset/verify`. Esse token carrega a authority `PASSWORD_RESET`; um token de acesso
comum não é aceito para confirmar uma nova senha.

---

## Arquitetura: Monolito Modular (Spring Modulith) + Hexagonal dentro de cada módulo

A aplicação é um único artefato implantável (um módulo Maven, um JAR), dividido internamente em
módulos do **Spring Modulith** cujas fronteiras são garantidas por teste (`ModularityTests`), e não
apenas por convenção. Cada módulo mantém sua própria **arquitetura Hexagonal** (ports & adapters);
o Modulith governa a fronteira *entre* módulos, enquanto a arquitetura hexagonal governa a estrutura
*interna* de cada um.

### Por que essa escolha

- **Fronteiras realmente verificadas**: separar apenas por pacotes não impede que um módulo futuro
  acesse os internos de outro sob pressão de prazo. `ApplicationModules.verify()` quebra o build no
  momento em que isso acontece.
- **Caminho de evolução sem reescrita**: tudo ainda roda em um único processo com um único banco —
  sem saltos de rede nem transações distribuídas — enquanto os pontos onde uma fronteira de serviço
  existiria já estão explícitos e testados.
- **Isolamento genuíno de regras de negócio** (herdado da Hexagonal, aplicado por módulo): o domínio
  de cada módulo pode ser testado sem subir o contexto do Spring, sem banco de dados e sem mocks
  pesados.
- **Decisão deliberada de aprendizado**: intencionalmente mais estruturado do que o projeto exige
  neste tamanho — o retorno é proteção contra atalhos que aparecem quando surgem três ou mais
  módulos e um prazo apertado.

### Módulos

| Módulo         | Tipo    | Responsabilidade                                                                                                                                                                                                                                          | Depende de                                 |
|----------------|---------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------|
| `kernel`       | `OPEN`  | Infraestrutura transversal sem conhecimento de negócio: hierarquia `DomainException`, `GlobalExceptionHandler`, `TraceIdFilter`, validação `@EnumValue`, **validação** de JWT (`JwtAuthenticationFilter`, `JwtTokenParser`), `SecurityConfig`, `AsyncConfig` | *(compartilhado — veja abaixo)*            |
| `identity`     | fechado | Contas de Customer/Staff, autenticação, emissão/verificação de OTP e **emissão** de JWT (`JwtJwtTokenIssuerAdapter`) — publica eventos e nunca chama outro módulo diretamente                                                                           | `kernel` (implícito)                       |
| `notification` | fechado | Transforma os eventos de `identity` em e-mails (SMTP + Thymeleaf) — é dono dos próprios textos, assuntos e templates                                                                                                                                      | `kernel` (implícito), apenas `identity.event` |

`kernel` é declarado uma única vez como módulo compartilhado (`@Modulithic(sharedModules = "kernel")`
em `OmnibusApplication`), então `identity` e `notification` têm acesso a ele sem precisar listá-lo
em `@ApplicationModule(allowedDependencies = ...)`. Ele é marcado como `type = Type.OPEN`
deliberadamente: não possui regras de negócio para proteger atrás de uma `@NamedInterface`, e tudo
nele foi feito para ser usado diretamente por qualquer módulo.

### Regra de dependência entre módulos

```text
kernel  ←  identity  →  (events)  →  notification
```

`kernel` não depende de nada. `identity` depende apenas de `kernel`. `notification` depende apenas
de `kernel` e de `identity.event` — um pacote exposto via `@NamedInterface("events")` com records
simples de evento (`OtpIssuedEvent`, `CustomerRegisteredEvent`,
`DuplicateRegistrationAttemptedEvent`, `PasswordResetCompletedEvent`,
`StaffVerificationEmailEvent`, `StaffRegisterEvent`). `identity` nunca importa nada de
`notification`, e `notification` nunca importa o modelo de domínio, ports ou persistência de
`identity` — apenas os records de evento. Na prática: os serviços de aplicação de `identity` chamam
`ApplicationEventPublisher.publishEvent(...)` em vez de algo como `EmailSenderPort`; o
`IdentityNotificationListener` (`@ApplicationModuleListener`) de `notification` reage a esses
eventos e decide como transformá-los em e-mail — incluindo a posse dos assuntos estáticos que não
derivam do domínio de `identity` (apenas o assunto/tag de `OtpIssuedEvent` e
`StaffVerificationEmailEvent` vêm de `TokenType`, conhecido apenas por `identity`).

### Verificação das fronteiras

```java
class ModularityTests {

  ApplicationModules modules = ApplicationModules.of(OmnibusApplication.class);

  @Test
  void verifiesModularStructure() {
    modules.verify();
  }
}
```

Isso não é um smoke test — é o critério de aceitação para cada decisão de fronteira descrita acima.
Se uma alteração futura fizer `notification` importar `identity.domain` diretamente, ou fizer
`kernel` depender de `identity`, esse teste falha apontando a referência indevida antes mesmo de
chegar a um PR.

### Estrutura de pacotes

```text
src/main/java/br/com/leao/gabriel/omnibus/
├── OmnibusApplication.java          # @Modulithic(sharedModules = "kernel")
│
├── kernel/                          # @ApplicationModule(type = OPEN)
│   ├── adapter/
│   │   ├── domain/exception/        # Hierarquia DomainException (NotFoundException, ConflictException, ...)
│   │   ├── in/web/
│   │   │   ├── exception/           # GlobalExceptionHandler (@RestControllerAdvice)
│   │   │   ├── filter/              # TraceIdFilter
│   │   │   ├── security/            # JwtAuthenticationFilter (apenas validação)
│   │   │   └── validation/enumvalue/
│   │   └── out/security/            # JwtTokenParser (apenas validação)
│   └── config/                      # SecurityConfig, AsyncConfig, OpenApiConfig
│
├── identity/                        # @ApplicationModule
│   ├── domain/
│   │   ├── model/                   # Customer, Staff, UserToken, TokenType, ...
│   │   ├── exception/               # Exceções de negócio concretas, estendendo os tipos base de kernel
│   │   └── port/out/                # CustomerRepositoryPort, JwtTokenIssuerPort, PasswordEncoderPort, ...
│   ├── event/                       # @NamedInterface("events") — única superfície exposta a notification
│   ├── application/
│   │   ├── usecase/                 # Interfaces de casos de uso (input ports)
│   │   ├── service/                 # Implementações — publicam eventos, nunca chamam notification
│   │   └── factory/
│   └── adapter/
│       ├── in/web/                  # Controllers, DTOs, validações (MinimumAge, PasswordMatches)
│       └── out/
│           ├── persistence/         # Entidades JPA, repositórios, *PersistenceAdapter
│           ├── mapper/              # Mappers MapStruct entre domínio e JPA
│           ├── security/            # JwtJwtTokenIssuerAdapter (apenas emissão), UserDetailsServiceImpl, ...
│           └── RedisOtpIssuanceRateLimiterAdapter.java
│
└── notification/                    # @ApplicationModule
    ├── application/                 # IdentityNotificationListener (@ApplicationModuleListener)
    └── adapter/out/                 # EmailNotifier, EmailTemplateRenderer, ThymeleafEmailConfig
```

### Por que o JWT é dividido entre `kernel` e `identity`

JWT envolve duas preocupações realmente distintas, por isso é dividido em vez de ficar inteiro em
um único módulo:

| Classe                                                   | Preocupação                                              | Módulo     | Justificativa                                                                                                                 |
|----------------------------------------------------------|----------------------------------------------------------|------------|-------------------------------------------------------------------------------------------------------------------------------|
| `JwtJwtTokenIssuerAdapter`                               | **Emissão** de tokens (implementa `JwtTokenIssuerPort`)  | `identity` | Todos os chamadores de `JwtTokenIssuerPort` estão nos serviços de aplicação de `identity` — nenhum outro módulo emite tokens. |
| `JwtTokenParser`, `JwtAuthenticationFilter`              | **Validação** de tokens em cada requisição               | `kernel`   | Os endpoints de todos os módulos passam pela mesma filter chain — isso é infraestrutura transversal, não privada de identity. |
| `SecurityConfig`                                         | `SecurityFilterChain`, CORS, method security             | `kernel`   | Configuração global de segurança HTTP.                                                                                        |
| `UserDetailsServiceImpl`, `BcryptPasswordEncoderAdapter` | Consulta/codifica credenciais de um tipo de conta        | `identity` | Trata de `Customer`/`Staff`, não de infraestrutura genérica.                                                                  |

O detalhe que tornou essa divisão segura: `JwtTokenParser.extractPurpose(Claims)` retorna uma
`String` simples, não o enum `TokenType` de `identity`. Assim, o filtro em `kernel` compara strings
puras (`"PASSWORD_RESET".equals(purpose)`), mantendo comportamento idêntico em runtime sem nenhum
acoplamento entre módulos.

> **Política de autorização atual**: `SecurityConfig` adota `anyRequest().authenticated()` por
> padrão, liberando explicitamente apenas os fluxos públicos: `/auth/**`, `POST /password-reset`,
> `POST /password-reset/verify`, `POST /admin/staff/activate`, `/v3/api-docs/**`, `/swagger-ui/**`,
> `/swagger-ui.html` e `/actuator/health`. A rota `POST /password-reset/confirm` exige
> `hasAuthority("PASSWORD_RESET")` — aceitando apenas o token temporário emitido por
> `JwtTokenIssuerPort.issuePasswordResetToken` após a validação do código, nunca um access token
> comum. O `@PreAuthorize` (com `RoleHierarchy`: `ADMIN` ⊃ `MANAGER` ⊃ `EDITOR` ⊃ `VIEWER`) já está
> ativo para métodos de serviço e controller. Quando os módulos de catálogo e pedidos forem
> implementados, os `GET` públicos correspondentes serão liberados explicitamente rota por rota.

---

## Contas de usuário: `Customer` e `Staff`

Em vez de uma única entidade genérica `User`, o domínio modela dois tipos de conta **estruturalmente
separados**, sem herança entre eles além de uma base compartilhada de identidade, refletindo que
clientes e colaboradores têm regras, campos e ciclos de vida diferentes:

- **`Customer`**: autocadastro público, exige idade mínima (18 anos), pode solicitar exclusão da
  própria conta (com período de carência de 90 dias antes da remoção definitiva).
- **`Staff`**: criado apenas por um administrador, possui papel (`VIEWER`, `MANAGER`, `EDITOR`,
  `ADMIN`) e código de colaborador (`employeeCode`) — nunca se autocadastra, nunca compra ou
  favorita produtos.

### Modelagem no banco (Class Table Inheritance)

`users` armazena o que é comum a qualquer conta (autenticação, status, tipo); `customer_profiles` e
`staff_profiles` guardam os dados específicos de cada tipo, ligados por FK/PK compartilhada — a
mesma técnica usada em `products`/`books`.

### Modelagem de domínio e persistência

- **Domínio**: `UserAccount` (abstrata) concentra validações compartilhadas (ex.: consistência entre
  `status` e `deletedAt`); `Customer` e `Staff` a estendem, cada uma com suas regras e campos.
- **JPA**: `UserJpaEntity` (abstrata, `@Inheritance(JOINED)`) mapeia a tabela base;
  `CustomerJpaEntity`/`StaffJpaEntity` mapeiam as tabelas filhas, com o discriminador
  (`account_type`) gerenciado automaticamente pelo Hibernate.
- **DTOs de requisição**: `RegisterCustomerRequest` e `RegisterStaffRequest` são *records*
  independentes, sem herança entre eles — os poucos campos em comum (`name`, `email`) são
  duplicados deliberadamente, evitando uma abstração forçada.

### Validação customizada (Bean Validation)

Além das anotações padrão (`@NotBlank`, `@Email`, `@Size`), o projeto define constraints
reutilizáveis (`@EnumValue` em `kernel`, `@MinimumAge` e `@PasswordMatches` em
`identity/adapter/in/web/validation/`):

- **`@MinimumAge`**: valida idade mínima a partir da data de nascimento, sem persistir idade
  calculada.
- **`@EnumValue`**: valida que uma `String` corresponde a uma constante de um enum arbitrário.
  Aplica-se apenas a campos `String`: DTOs que já declaram o tipo enum diretamente (como
  `RegisterStaffRequest`) não precisam dela, pois o Jackson rejeita valores desconhecidos ao ler o
  body e o `GlobalExceptionHandler` responde `400`.
- **`@PasswordMatches`**: constraint de nível de classe (via interface `PasswordConfirmable`,
  implementada pelos *records*) que compara `password` e `confirmPassword`. Está presente apenas nas
  requisições que realmente carregam ambos os campos (`RegisterCustomerRequest`,
  `ResetPasswordRequest`, `ActivateStaffRequest`).

### Testes das validações customizadas

As constraints customizadas têm testes unitários isolados, verificando suas regras sem subir o
contexto do Spring:

- **`EnumValueValidatorTest`**: valida valores aceitos, valores inválidos (listando os aceitos na
  mensagem), sensibilidade a maiúsculas/minúsculas e valores `null`.
- **`MinimumAgeValidatorTest`**: valida a idade mínima configurada, incluindo abaixo do limite,
  exatamente no limite, um dia antes de completar 18 anos e `null`.
- **`PasswordMatchesValidatorTest`**: valida senhas iguais, diferentes, case sensitivity, valores
  `null` e garante que a violação seja atribuída ao campo `confirmPassword`.

Os DTOs de requisição também são validados por um `Validator` real
(`RegisterCustomerRequestTest`, `RegisterStaffRequestTest`, `ActivateStaffRequestTest`,
`VerifyCodeRequestTest`, `ResetPasswordRequestTest`), verificando a combinação de anotações em cada
record.

### Tratamento de erros

Um `@RestControllerAdvice` centralizado (`GlobalExceptionHandler`) traduz exceções de domínio e de
validação em respostas HTTP padronizadas, incluindo um `traceId` gerado por requisição (via `MDC`)
para correlacionar logs e respostas. As exceções de domínio seguem uma hierarquia por categoria
(`NotFoundException`, `ConflictException`, `ForbiddenException`, `BusinessRuleViolationException`),
então novas exceções específicas não exigem alterar o handler central. Há também tratamento dedicado
para `DataIntegrityViolationException`, convertido em um `409 Conflict` genérico
(`"Request already in progress; please try again"`), como rede de segurança para corridas em índices
únicos.

---

## Autenticação (JWT)

Login e emissão de tokens seguem a mesma separação ports/adapters do restante do projeto:

- **`LoginUseCase`** (input port) é implementado por `AuthenticationService`, que localiza a conta
  (verificando `Customer` e depois `Staff`), valida a senha usando `PasswordEncoderPort` e o status
  (`ACTIVE`), e delega a emissão do token a `JwtTokenIssuerPort`. Quando o e-mail não existe ou
  quando `passwordHash` é `null` (staff em `PENDING_ACTIVATION`), executa a comparação contra um
  `DUMMY_PASSWORD_HASH` BCrypt para mitigar ataques de timing side-channel e evitar chamadas com
  `null` ao encoder.
- **`JwtJwtTokenIssuerAdapter`** (`identity/adapter/out/security/`) e **`JwtTokenParser`**
  (`kernel/adapter/out/security/`) isolam toda a dependência de `io.jsonwebtoken`.
- **`JwtAuthenticationFilter`** (`kernel/adapter/in/web/security/`) intercepta cada requisição,
  valida o token no cabeçalho `Authorization` e popula o `SecurityContext`, habilitando
  `@PreAuthorize` em serviços e controllers.
- **`RoleHierarchy`** (`SecurityConfig`) declara que `ADMIN` implica `MANAGER`, que implica
  `EDITOR`, que implica `VIEWER` — uma única checagem `hasRole('VIEWER')` já admite os papéis
  superiores.

### Prevenção de enumeração de usuários

`POST /auth/register`, `POST /auth/resend-activation` e `POST /password-reset` **sempre retornam a
mesma resposta** (`202 Accepted` com mensagem genérica), independentemente de o e-mail já existir,
já estar ativo, estar em cooldown, ter atingido o limite diário ou nem estar cadastrado. O resultado
real é comunicado exclusivamente por e-mail. Da mesma forma, `POST /auth/login` nunca distingue
"e-mail não encontrado" de "senha incorreta", e a verificação de código (`POST /auth/activate`,
`POST /password-reset/verify`) sempre responde com o mesmo erro genérico (`403 Forbidden` via
`ForbiddenException`).

Como consequência, `RegisterCustomerUseCase.execute()` e `SendOtpUseCase.execute()` não retornam o
`Customer` nem revelam se algum e-mail foi de fato enviado.

### Verificação por código (OTP): ativação de conta e redefinição de senha

A confirmação de conta e a redefinição de senha usam um **código numérico de 6 dígitos** (mais
amigável em dispositivos móveis e imune a scanners de e-mail corporativos que "clicam" links). O
mecanismo é compartilhado por ativação de conta, redefinição de senha e (futuramente) alteração de
e-mail, todos apoiados na tabela `user_tokens`:

- **`UserToken`** (domínio) armazena apenas o **hash SHA-256** do código — nunca o valor em texto
  claro — junto com o tipo (`ACCOUNT_ACTIVATION`, `PASSWORD_RESET`, `EMAIL_CHANGE`), expiração,
  contagem de tentativas e status. Um token revogado após a terceira tentativa errada também grava
  `revokedAt`.
- **`VerificationTokenIssuer`** (componente compartilhado em `identity/application/service/`)
  centraliza a emissão: checa o limite diário via Redis, revoga qualquer token ainda ativo do usuário
  (com `SELECT ... FOR UPDATE` para serializar emissões concorrentes), gera o novo código, persiste
  o hash e retorna o valor em texto claro apenas para o chamador enviar por e-mail. Expõe também
  `tryIssue(...)`, que retorna `Optional.empty()` ao atingir o limite diário sem lançar exceção nem
  marcar a transação como *rollback-only*, preservando respostas silenciosas nos endpoints públicos.
- **`OtpVerifier`** (componente compartilhado) concentra a validação: compara o hash do código
  informado usando `MessageDigest.isEqual` (tempo constante) contra o token mais recente do tipo,
  impondo o **máximo de 3 tentativas** antes de exigir um novo código.
- **`ActivateAccountService`** usa `OtpVerifier` com `TokenType.ACCOUNT_ACTIVATION`; em caso de
  sucesso, ativa a conta e já emite um access token.
- **`VerifyPasswordResetService`** usa o mesmo `OtpVerifier` com `TokenType.PASSWORD_RESET`; em caso
  de sucesso, emite um **token temporário de escopo restrito** (authority `PASSWORD_RESET`) via
  `JwtTokenIssuerPort.issuePasswordResetToken`. O `JwtAuthenticationFilter` valida que a claim
  `purpose` corresponde a `PASSWORD_RESET` antes de aceitar essa authority.
- **`ResetPasswordService`** altera a senha do `Customer` autenticado pelo token de reset,
  codificando-a via `PasswordEncoderPort`.
- **`SendOtpService`** unifica o (re)envio de códigos OTP: valida elegibilidade via
  `Customer.canUseOtp`, respeita o **cooldown de 60 segundos** (`UserToken.isResendAllowed`), usa
  `VerificationTokenIssuer.tryIssue(...)` e publica `OtpIssuedEvent`. Qualquer cenário de não envio
  (e-mail desconhecido, status inelegível, cooldown ativo ou limite diário esgotado) retorna
  silenciosamente para evitar enumeração de usuários.
- **`AuthenticatedPrincipalFactory`** centraliza a criação de `AuthenticatedPrincipal` para
  `Customer` e `Staff`, reusada por `AuthenticationService` e `ActivateAccountService`.

**Quais contas podem usar cada código.** A regra vive no domínio, em `Customer.canUseOtp(TokenType)`:

| Tipo de código                    | Permitido apenas enquanto o cliente está… |
|-----------------------------------|-------------------------------------------|
| `ACCOUNT_ACTIVATION`              | `PENDING_ACTIVATION`                      |
| `PASSWORD_RESET` / `EMAIL_CHANGE` | `ACTIVE`                                  |

`Customer.activate()` aplica a mesma restrição (lança `IllegalStateException` para qualquer outro
status, exatamente como `Staff.activate()`).

Detalhe importante de `@Transactional`: por padrão, uma `RuntimeException` não tratada desfaz toda
a transação — inclusive o incremento do contador de tentativas. Por isso `ActivateAccountService` e
`VerifyPasswordResetService` declaram
`@Transactional(noRollbackFor = {InvalidVerificationCodeException.class,
VerificationAttemptsExceededException.class})`.

### Limite de emissão de códigos (Redis)

Além do limite de tentativas por código (Postgres), existe um **limite de 3 códigos emitidos por
tipo/usuário a cada 24 horas** (janela móvel), implementado no Redis com `INCR` atômico + `EXPIRE`
(TTL definido apenas na primeira ocorrência da chave). Essa é deliberadamente a única
responsabilidade do Redis no projeto até o momento.

---

## Contas de Staff: cadastro administrativo e ativação por link

Colaboradores nunca se autocadastram. O fluxo tem duas etapas:

1. **`POST /admin/staff/register`** — restrito a `ADMIN` (`@PreAuthorize("hasRole('ADMIN')")`). O
   administrador envia nome, e-mail, papel, código de colaborador, departamento e data de
   contratação — **sem senha**. `RegisterStaffService` valida que o e-mail contém o
   `spring.mail.prefix` configurado, verifica unicidade de e-mail e `employeeCode`, salva o `Staff`
   como `PENDING_ACTIVATION` sem `passwordHash`, emite o token de ativação e publica
   `StaffVerificationEmailEvent`.
2. **`POST /admin/staff/activate`** — público, pois a pessoa ainda não tem credenciais. O
   colaborador abre o link recebido por e-mail, escolhe uma senha e confirma. `ActivateStaffService`
   busca o token pelo hash, carrega o colaborador, ativa a conta com a senha codificada e revoga o
   token na mesma transação.

Decisões de design relevantes:

- **Token aleatório longo em vez de código de 6 dígitos**: válido por **48 horas**, com 256 bits de
  entropia (`SecureActivationTokenGeneratorAdapter`, Base64 URL-safe, 43 caracteres). Apenas o hash
  SHA-256 é armazenado na tabela `user_tokens`.
- **O evento carrega o *token puro*, e apenas `notification` monta a URL**:
  `StaffVerificationEmailEvent` carrega o token bruto; `IdentityNotificationListener` combina com
  `app.frontend-url` para gerar `<frontend>/admin/staff/activate?token=<token>`.
- **Mesma resposta para qualquer link inválido**: token desconhecido, expirado, usado ou de conta
  inelegível lançam sempre `InvalidActivationTokenException` (`400`).
- **Nenhum token na resposta HTTP**: o `201 Created` retorna apenas a confirmação genérica
  (`StaffRegistrationResponse`).

> **Limitação conhecida**: a validação de e-mail corporativo usa `contains`, o que é mais fraco que
> um `endsWith` no domínio. Como o default atual de `MAIL_PREFIX` é `@`, vale endurecer essa regra
> quando `MAIL_PREFIX` passar a exigir um domínio explícito (ex.: `@omnibus.com`).

---

## Notificações por e-mail

O envio de e-mails pertence integralmente ao módulo `notification` e é disparado por **eventos de
aplicação** publicados por `identity` via `ApplicationEventPublisher`:

- **`IdentityNotificationListener`** (`notification/application/`, um `@ApplicationModuleListener`
  por evento) é a única classe de `notification` que importa algo de `identity` — e apenas os
  records de `identity.event`.
- **`EmailNotifier`** (`notification/adapter/out/`) monta a `MimeMessage` via `JavaMailSender` e
  delega a renderização HTML ao `EmailTemplateRenderer`. É `@Async` para não bloquear a requisição
  HTTP nem introduzir vazamento de tempo (timing attack) nos fluxos anti-enumeração.
- **`EmailTemplateRenderer`** / **`ThymeleafEmailConfig`** (`notification/adapter/out/`) renderizam
  os templates em `src/main/resources/notification/templates/email/`, com `layout.html` e
  `staff-layout.html` compartilhados e uma subpasta por módulo (`identity/...`).
- **`AsyncConfig`** (`kernel/config/`) define o executor usado pelos métodos `@Async`.

Eventos publicados atualmente:

| Evento                                | Quando é publicado                                                  |
|---------------------------------------|---------------------------------------------------------------------|
| `OtpIssuedEvent`                      | Emissão de código (ativação de conta ou redefinição de senha)       |
| `DuplicateRegistrationAttemptedEvent` | Tentativa de cadastro com e-mail já registrado                      |
| `PasswordResetCompletedEvent`         | Confirmação de senha alterada com sucesso                           |
| `CustomerRegisteredEvent`             | Confirmação de cadastro/ativação concluída                          |
| `StaffVerificationEmailEvent`         | Administrador cadastrou um colaborador (link de ativação)           |
| `StaffRegisterEvent`                  | Colaborador ativou a própria conta                                  |

Em desenvolvimento, os e-mails são capturados por uma caixa virtual do Mailtrap (veja
[E-mail em desenvolvimento](#e-mail-em-desenvolvimento-mailtrap)).

---

## Modelagem de dados (implementada)

O schema inicial (`V1__create_initial_schemas.sql`) já está versionado via Flyway, seguido por
`V2__create_event_publication_table.sql` (outbox do Spring Modulith) e
`V3__allow_null_password_hash_for_pending_staff_activation.sql` (permite `password_hash` nulo apenas
para `STAFF` em `PENDING_ACTIVATION`). Principais decisões:

- **Class Table Inheritance**: usada em `products`/`books` e em
  `users`/`customer_profiles`/`staff_profiles`.
- **Entidades associativas ricas**: relacionamentos N:N com atributos próprios (`book_authors`,
  `product_languages`).
- **Ciclo de vida via `status`**: `PENDING_ACTIVATION`, `ACTIVE`, `PENDING_DELETION`, `SUSPENDED` e
  `BANNED`.
- **Tokens de uso único (`user_tokens`)**: armazena apenas o hash SHA-256 (sem `unique` no
  `token_hash`, pois códigos de 6 dígitos podem colidir), com índice único parcial
  `ux_user_token_one_active` (`WHERE token_status = 'ACTIVE'`) garantindo no banco no máximo um token
  ativo por usuário.
- **UUID como PK de `users`**: evita enumeração de contas por URL. Catálogo usa `BIGINT`
  sequencial.
- **Soft delete e retenção**: usuários e produtos não são removidos fisicamente no fluxo comum.
- **Busca full-text nativa do PostgreSQL**: índice `GIN` sobre
  `to_tsvector('portuguese', title || description)` em `products`.

---

## Configuração de ambientes (implementada)

O projeto usa **Spring Profiles**:

| Perfil          | Banco de dados                                     | Log              |
|-----------------|----------------------------------------------------|------------------|
| `dev` (padrão)  | PostgreSQL local via Docker Compose                | Verboso (`debug`) |
| `prod`          | PostgreSQL configurado via variáveis de ambiente   | Enxuto (`warn`)  |
| `test`          | Testcontainers PostgreSQL                          | Enxuto           |

`jwt.secret` **não possui valor padrão** em `application.yaml` — em produção a variável `JWT_SECRET`
é obrigatória. Defaults existem apenas em `application-dev.yml` e `application-test.yml`. Consulte
`.env.example` para a lista completa de variáveis.

---

## Executando o projeto

### Pré-requisitos

- Java 21+
- Maven 3.9+ (ou o Maven Wrapper incluso: `./mvnw`)
- Docker + Docker Compose

### Passos

```bash
# Clone o repositório
git clone https://github.com/<seu-usuario>/omnibus-api.git
cd omnibus-api

# Suba PostgreSQL e Redis localmente
docker compose up -d

# Configure as credenciais de e-mail (necessárias para o fluxo de ativação)
cp .env.example .env
# preencha MAIL_USERNAME/MAIL_PASSWORD com uma caixa de testes (veja abaixo)

# Execute o pipeline completo de verificação
./mvnw clean verify
```

O comando `verify` compila o projeto, executa os testes automatizados, aplica as migrations do
Flyway e valida formatação e estilo de código.

### E-mail em desenvolvimento (Mailtrap)

Em desenvolvimento, recomenda-se usar o **Mailtrap Email Testing (sandbox)** — nenhum e-mail é
enviado de fato, permitindo inspecionar o HTML renderizado de cada template:

```text
MAIL_HOST=sandbox.smtp.mailtrap.io
MAIL_PORT=2525
MAIL_USERNAME=<seu usuario da inbox de testes>
MAIL_PASSWORD=<sua senha da inbox de testes>
```

Não confunda com o produto **Email Sending** (`live.smtp.mailtrap.io`), que envia e-mails reais.

### Executando apenas os testes

```bash
./mvnw test                                   # todos os testes
./mvnw test -Dtest=PasswordMatchesValidatorTest # uma classe específica
./mvnw test -Dtest='*ServiceTest'             # todos os testes de serviço
```

### Acessando o banco localmente

- **Host**: `localhost`
- **Porta**: `5432`
- **Banco**: `omnibus`
- **Usuário**: `postgres`
- **Senha**: `postgres`

### Inspecionando o Redis localmente

```bash
docker exec -it omnibus-redis redis-cli
```

Dentro do prompt, `KEYS *` lista as chaves ativas (ex.: contadores de rate limit).

---

## Integração Contínua (CI)

O projeto usa **GitHub Actions** para executar verificações automaticamente em todo `push` e
`pull request` para `main`:

```text
                         ┌── Testes ───────────────┐
                         │                         │
Push / Pull Request ─────┤                         ├──→ Build
                         │                         │
                         └── Qualidade de código ──┘
```

- **Testes**: `./mvnw test`
- **Qualidade de código**: **Spotless** (Google Java Format) e **Checkstyle** (`google_checks.xml`)
- **Build**: `./mvnw clean package -DskipTests` (após sucesso das etapas anteriores)

> O mesmo pipeline deve ser executado localmente antes de commitar com `./mvnw clean verify`.

---

## Qualidade de código e testes

- **Spotless**: valida formatação Google Java Format (`./mvnw spotless:apply` para corrigir).
- **Checkstyle**: audita o código contra `google_checks.xml` e **quebra o build** em violações
  (`./mvnw checkstyle:check`).
- **JUnit 5 + Mockito + AssertJ**: testes unitários isolando apenas ports e colaboradores (nunca
  objetos de domínio), cobrindo bordas, matrizes parametrizadas e propriedades de segurança.
- **`ModularityTests`**: executa `ApplicationModules.verify()` garantindo as fronteiras entre
  `kernel`, `identity` e `notification`.
- **`OmnibusApplicationTests`**: sobe a aplicação completa com PostgreSQL real via Testcontainers e
  executa as migrations do Flyway.

---

## Roadmap

- [x] **Etapa 1** — Modelagem de dados (PostgreSQL + Flyway), configuração de ambientes, arquitetura
  hexagonal, CI e ferramentas de qualidade
- [x] **Etapa 2** — Domínio, ports, adapters de persistência, DTOs, validações e testes unitários de
  `Customer` (cadastro sem enumeração de e-mail)
- [x] **Migração para monolito modular** — reorganização em `kernel`, `identity` e `notification`
  com Spring Modulith; e-mail desacoplado de `identity` via eventos de aplicação
- [ ] **Etapa 3** — Autenticação e autorização com Spring Security + JWT — *em andamento: login,
  `JwtAuthenticationFilter`, `RoleHierarchy`, ativação por código OTP (rate limit via Redis),
  reenvio com cooldown, reset de senha completo (solicitar código, verificar e confirmar com token
  de escopo restrito), cadastro de `Staff` restrito a `ADMIN` com ativação por link, notificações
  por e-mail com Thymeleaf e emissão de token pós-ativação concluídos e testados; pendentes:
  alteração de e-mail e refresh tokens*
- [ ] **Etapa 4** — Carrinho de compras e pedidos
- [ ] **Etapa 5** — Lista de desejos com notificação de reposição de estoque

---

## Licença

Este projeto está licenciado sob a licença MIT.
