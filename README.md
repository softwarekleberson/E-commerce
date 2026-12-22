<div align="center">

# 🛒 Clean Ecommerce

### API de e-commerce em Java e Spring Boot, organizada por capacidades de negócio.

[![Java](https://img.shields.io/badge/Java-25-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5.0-6DB33F?style=for-the-badge&logo=springboot)](https://spring.io/projects/spring-boot)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?style=for-the-badge&logo=mysql)](https://www.mysql.com/)
[![Redis](https://img.shields.io/badge/Redis-7-DC382D?style=for-the-badge&logo=redis)](https://redis.io/)

**Clean Architecture · DDD · SOLID · Spring**

</div>

## Sobre

O Clean Ecommerce é uma API backend para operações de comércio eletrônico. O projeto explora modelagem de domínio, separação de responsabilidades e integração entre funcionalidades como clientes, catálogo, carrinho, pedidos, pagamentos e estoque.

A aplicação está organizada em módulos Java sob `com.cleancode.ecommerce`. Cada módulo pode ter uma estrutura própria; em geral, controllers recebem requisições HTTP, a aplicação coordena os casos de uso e o domínio concentra modelos e regras. Adaptadores de infraestrutura conectam esses componentes a banco de dados, cache e serviços do Spring.

## Módulos

| Módulo | Responsabilidade geral | Guia do módulo |
|---|---|
| `adm` | Operações administrativas, incluindo pedidos, clientes, vouchers e relatórios | [README](src/main/java/com/cleancode/ecommerce/adm/README.md) |
| `cart` | Carrinho, itens e coordenação de reservas | [README](src/main/java/com/cleancode/ecommerce/cart/README.md) |
| `customer` | Cadastro, perfil, endereços e cartões de clientes | [README](src/main/java/com/cleancode/ecommerce/customer/README.md) |
| `event` | Eventos locais usados na comunicação entre funcionalidades | [README](src/main/java/com/cleancode/ecommerce/event/README.md) |
| `order` | Pedidos, itens e ciclo de vida | [README](src/main/java/com/cleancode/ecommerce/order/README.md) |
| `payment` | Checkout e processamento de pagamentos | [README](src/main/java/com/cleancode/ecommerce/payment/README.md) |
| `product` | Catálogo de produtos | [README](src/main/java/com/cleancode/ecommerce/product/README.md) |
| `recommendation` | Recomendações de produtos por regras, com base em compras e wishlist | [README](src/main/java/com/cleancode/ecommerce/recommendation/README.md) |
| `voucher` | Vouchers e descontos | [README](src/main/java/com/cleancode/ecommerce/voucher/README.md) |
| `replacement` | Solicitações de troca e substituição | [README](src/main/java/com/cleancode/ecommerce/replacement/README.md) |
| `shared` | Configuração, kernel compartilhado, exceções e utilitários | [README](src/main/java/com/cleancode/ecommerce/shared/README.md) |
| `stock` | Estoque, entradas, saídas e reservas | [README](src/main/java/com/cleancode/ecommerce/stock/README.md) |
| `user` | Modelo de usuário e entrada de autenticação | [README](src/main/java/com/cleancode/ecommerce/user/README.md) |
| `wishlist` | Lista de desejos e integração com eventos do carrinho | [README](src/main/java/com/cleancode/ecommerce/wishlist/README.md) |

O [guia de arquitetura](doc/docs/architecture.md) apresenta a visão do sistema e os fluxos entre módulos. As [decisões arquiteturais](doc/docs/adr/README.md) registram as decisões de projeto.

## Tecnologias e infraestrutura

- Java 25 e Spring Boot 3.5;
- Spring MVC, validação, Spring Security e JWT;
- Spring Data JPA, Hibernate, MySQL 8 e Flyway;
- Spring Data Redis e Spring Cache;
- Actuator, Micrometer e Prometheus;
- SpringDoc OpenAPI;
- Maven Wrapper, JUnit e JaCoCo;
- Docker Compose para MySQL, Redis, Prometheus, Grafana, exporters e Adminer.

## Executar localmente

### Pré-requisitos

- JDK 25;
- Docker com o plugin Docker Compose;
- Maven Wrapper incluído no repositório.

### Configurar ambiente

Copie `.env.example` para `.env` e defina os valores exigidos para MySQL, Redis, Grafana e assinatura JWT. Não compartilhe credenciais reais.

```bash
cp .env.example .env
docker compose up -d
```

Inicie a aplicação em outro terminal:

```bash
./mvnw spring-boot:run
```

No Windows, use `mvnw.cmd spring-boot:run`.

As configurações da aplicação ficam em `src/main/resources/application.properties`. O Compose publica MySQL em `3307`, Redis em `127.0.0.1:6379`, Prometheus em `9090`, Grafana em `3000` e Adminer em `8085`.

### Configurar senha do Redis

Defina `REDIS_PASSWORD` no `.env` com uma senha forte. Ela é usada pelo Redis, pela aplicação Spring Boot e pelo Redis Exporter:

```dotenv
REDIS_PASSWORD=gere-uma-senha-forte-e-segura
```

Você pode gerar uma senha aleatória no Linux ou macOS com:

```bash
printf 'REDIS_PASSWORD=%s\n' "$(openssl rand -hex 32)"
```

Adicione o resultado ao `.env` sem compartilhar ou versionar o arquivo. Após alterar a senha, reinicie a infraestrutura:

```bash
docker compose up -d --force-recreate redis redis_exporter
```

O Redis mantém somente o bind local `127.0.0.1:6379`. O acesso aos dados requer autenticação, e o Redis Exporter usa a mesma senha para coletar métricas no Prometheus.

### Coletar métricas protegidas da aplicação

O endpoint `/actuator/prometheus` exige autenticação de um usuário ADM. Com a aplicação em execução, gere um JWT local para o Prometheus:

```bash
python3 prometheus/update_spring_boot_token.py
```

Informe o e-mail e a senha de um ADM quando solicitado. A senha não é exibida nem armazenada; o token fica em `prometheus/secrets/spring_boot_jwt`, ignorado pelo Git, e é legível pelo grupo configurado para o container Prometheus. Se o grupo primário do seu usuário não for `1000`, ajuste `PROMETHEUS_SECRET_GID` no `.env` para o valor de `id -g` antes de gerar o token.

O JWT expira após uma hora (`jwt.expiration-ms`). Execute o utilitário novamente quando o alvo `spring-boot` voltar a apresentar 401 ou 403 em `http://localhost:9090/targets`.

## API e documentação

Com a aplicação em execução, a interface Swagger UI fica em `http://localhost:8080/swagger-ui/index.html` e o documento OpenAPI em `http://localhost:8080/v3/api-docs`.

### Autenticação por cookie

O login (`POST /auth/login`) grava o JWT em um cookie `HttpOnly` chamado `access_token`; o token não é devolvido no JSON. Antes do login e de requisições que alteram dados, o cliente deve chamar `GET /auth/csrf`, enviar o valor `token` retornado no header `X-XSRF-TOKEN` e incluir cookies nas requisições. O logout é feito por `POST /auth/logout`.

Configure `CORS_ALLOWED_ORIGINS` com as origens exatas do frontend, separadas por vírgula. Em produção, use HTTPS e `AUTH_COOKIE_SECURE=true`; `AUTH_COOKIE_SAME_SITE` usa `Lax` por padrão e deve ser `None` apenas quando frontend e API estiverem em sites diferentes. Para `SameSite=None`, `Secure` também precisa estar habilitado. O utilitário de token do Prometheus usa esse mesmo fluxo; o bearer token continua aceito somente nos endpoints do Actuator.

## Testes e cobertura

Execute os testes com:

```bash
./mvnw test
```

Para gerar o relatório JaCoCo:

```bash
./mvnw verify
```

O relatório é escrito em `target/site/jacoco/`.

## Estrutura do repositório

```text
src/main/java/com/cleancode/ecommerce/  Código da aplicação, por módulo
src/main/resources/                     Configurações e migrações Flyway
src/test/                               Testes automatizados
doc/docs/architecture.md                Índice e visão da arquitetura
doc/docs/adr/                           Decisões arquiteturais
docker-compose.yml                      Serviços locais de apoio
```

## Autor

**Kleberson Santos**

[GitHub](https://github.com/softwarekleberson) · [LinkedIn](http://linkedin.com/in/klebersondossantossilva01)
