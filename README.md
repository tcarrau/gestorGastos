# Gestor de Gastos

Aplicación web para gestionar gastos compartidos en grupos y calcular balances/deudas.

## Stack Tecnológico

- **Backend:** Java 21 + Spring Boot + Maven
- **Frontend:** React + TypeScript + Vite
- **Base de datos:** PostgreSQL (configurable vía `docker-compose.yml`)

## Estructura del Proyecto

```text
gestorGastos/
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/gestorgastos/
│   │   │   │   ├── controller/     # Endpoints REST (/api/groups, /api/expenses, /api/balances)
│   │   │   │   ├── service/        # Lógica de negocio (ej. algoritmo de división de deudas)
│   │   │   │   ├── model/          # Entidades JPA / modelos de base de datos
│   │   │   │   ├── repository/     # Repositorios Spring Data JPA
│   │   │   │   ├── dto/            # Objetos de transferencia de datos (Request/Response)
│   │   │   │   ├── middleware/     # Filtros de auth, validación y manejo global de errores
│   │   │   │   └── GestorGastosApplication.java
│   │   │   └── resources/
│   │   │       └── application.yml
│   │   └── test/
│   │       └── java/com/gestorgastos/
│   │           └── service/        # Tests unitarios (cálculo de deudas, etc.)
│   ├── .env.example
│   └── pom.xml
│
├── frontend/
│   ├── src/
│   │   ├── pages/                  # Vistas principales (Login, Grupos, DetalleGrupo)
│   │   ├── components/             # Componentes reutilizables (ExpenseCard, BalanceSummary, Modal)
│   │   ├── services/               # Llamadas HTTP al backend (api.ts, groupsService.ts)
│   │   ├── hooks/                  # Hooks reutilizables de estado/fetching
│   │   ├── types/                  # Tipos/interfaces compartidas (Group, Expense, Debt)
│   │   ├── App.tsx
│   │   └── main.tsx
│   ├── index.html
│   ├── package.json
│   ├── tsconfig.json
│   ├── vite.config.ts
│   └── .env.example
│
├── docker-compose.yml
├── .gitignore
└── README.md
```

## Primeros pasos

### Base de datos
```bash
docker compose up -d db
```

### Backend
```bash
cd backend
cp .env.example .env
mvn spring-boot:run
```

### Frontend
```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```
