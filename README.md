# ROBO DERIV — Android (100% Kotlin)

App Android **100% Kotlin** (Jetpack Compose) — migração do mockup web do RoboDeriv.

## ✨ Funcionalidades
- **Login Deriv real** por token `pat_…` — API ATUAL (2026): REST `api.derivws.com/trading/v1/options/accounts` (Bearer + Deriv-App-ID) → OTP → **WebSocket já autenticada** · saldo e ticks ao vivo.
- **Guarda de segurança**: contas REAIS são bloqueadas por política — apenas conta DEMO (Virtual).
- **Motor de dígitos** com as fórmulas reais (janelas 25/50/100 · hot/cold · FORÇA).
- **CATALOGAÇÃO** — cópia exata do `core/scanner.py` do Termux (PASSO 3.5 · tabela + 🏆 MELHOR PAR).
- **ESCOLHA DO PAR** — matemática real (p̂ × prob. justa → margem · VE · VE ajustado).
- **Trader simulado** (MODO SIMULAÇÃO) com MARTI-ESCUDO (gale ×1.25, máx. 4, só após perda) — liquidação pelo próximo dígito real do feed.
- Faixa arrastável (percentagens ↔ gráfico do par), stepper ANALYZING → OPEN → CLOSED, TRADER/NOTIFICAÇÕES.

## 🔨 Build
- Gradle 8.9 · AGP 8.7.2 · Kotlin 2.0.20 · Compose BOM 2024.10.01 · minSdk 24 · targetSdk 35
- **CI obrigatória**: cada push a `main` compila o APK pelo GitHub Actions (`.github/workflows/android-ci.yml`) e publica os artefactos.

```bash
./gradlew assembleDebug
```

## 🔒 Segurança
- O token Deriv é guardado **só no telemóvel** (SharedPreferences privado) — nunca em logs, nunca no git.
- APENAS conta DEMO. Contas reais são rejeitadas no `authorize`.
- O token API Deriv deve ter permissões mínimas (leitura + trade em demo) e ser revogado quando deixar de ser preciso.

---
_Martingale: só após perda · gales ≤ 4 · SL rígido · ticket 1 tick · transparência total de perdas._
