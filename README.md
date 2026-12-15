# BREACH//OS

Launcher Android com estética de Breach Protocol (Cyberpunk 2077). Java puro, zero dependências.

## Gerar o APK
- **GitHub Actions:** suba o projeto num repositório; o workflow `Build APK` roda a cada push na `main`
  (ou manualmente em Actions → Build APK → Run workflow). O APK sai em *Artifacts* → `BreachOS-apk`.
- **Android Studio:** File → Open → pasta `BreachOS` → Build → Build APK(s).

## Usar
1. Instale o APK e aperte Home → escolha **BREACH//OS** → "Sempre".
   (Ou: Configurações → Apps → Apps padrão → App de início.)
2. Deslize ↑ ou toque em **[ JACK IN ]** pra lista de apps. Busca ignora acento; Enter abre o primeiro resultado.
3. Segure um app → fixar nos **QUICKHACKS** (até 8), info, desinstalar.
4. Toque no relógio → alarmes. **Segure o relógio** → SYS.CONFIG (ícones neon, animação, teclado, scanlines).
5. Deslize ↓ na tela inicial → notificações.
6. **Segure [ JACK IN ]** (ou SYS.CONFIG → Cores) → SYS.COLOR: rodinha de matiz/saturação, barra de brilho,
   campo hex e temas prontos (SAMURAI, ARASAKA, NETWATCH, MILITECH, KIROSHI, PHOSPHOR). Edita primária,
   secundária, alerta e fundo.
7. Efeitos sonoros são sintetizados pelo próprio app (nenhum arquivo de áudio). Ficam mudos com o
   celular no silencioso/vibrar; dá pra desligar no SYS.CONFIG. O volume segue o volume do sistema.

## Observação
O APK do Actions é assinado com uma chave de debug gerada na hora, que muda a cada build.
Pra atualizar, desinstale a versão anterior antes (você perde só os quickhacks fixados).
