# BREACH//OS

Launcher Android com estética de Breach Protocol (Cyberpunk 2077). Java puro, zero dependências.

## Gerar o APK
- **GitHub Actions:** suba o projeto num repositório; o workflow `Build APK` roda a cada push na `main`
  (ou manualmente em Actions → Build APK → Run workflow). O APK sai em *Artifacts* → `BreachOS-apk`.
- **Android Studio:** File → Open → pasta `BreachOS` → Build → Build APK(s).

## Usar (v1.7)
1. Instale o APK e aperte Home → escolha **BREACH//OS** → "Sempre".
2. **Gavetas** (coluna da direita): QUICKHACKS, COMMS, MEDIA, NETRUN, ARCADE e NAV. Os apps são separados
   automaticamente; segure um app → "Mover para gaveta…" pra corrigir. **ACCESS ALL** (ou deslizar ↑) abre a lista completa.
3. Segure um app → fixar nos QUICKHACKS (até 12), mover de gaveta, info, desinstalar.
4. **CFG** (ou segurar o relógio) → SYS.MENU: efeitos/animações, cores, sons e launcher padrão.
5. **SYS.COLOR**: rodinha, brilho, hex e temas prontos. Atalho: segurar ACCESS ALL.
6. **SYS.AUDIO**: volume e troca de cada um dos 8 efeitos por um MP3 seu (curto, até ~1,5 MB), com teste e
   botão pra voltar ao som original. Os sons ficam mudos com o celular no silencioso.
7. Toque no relógio → alarmes. Deslize ↓ → notificações. Toque no terminal → lista completa.
8. **IMG.FEED (v1.2)**: dois porta-retratos — 01 no topo (com a barra de **HP** = bateria embaixo) e 02 no
   monitor. Toque num quadro vazio pra escolher a foto; toque numa foto = glitch; segure = menu. No menu
   (CFG → Fotos) dá pra trocar o efeito da camada (GLITCH, CRT, GAME BOY, LIMPO), a cor e a opacidade.
9. **SIGIL (v1.3)**: CFG → Emblemas. Emblema 01 fica parado ao lado do relógio, com scanline;
   emblema 02 gira no centro do monitor (lento/médio/rápido). As imagens vêm do celular; PNG com fundo
   transparente fica melhor. Sem emblema 02, o centro volta a mostrar a bateria.
10. Animações rodam a 30 fps só com a tela inicial visível; dá pra desligar em "Efeitos e animações".

### Novidades da v1.4
- **Gavetas suas**: segure uma gaveta → renomear (nome, código, subtítulo), mover pra cima/baixo, apagar.
  Role a coluna pra baixo pra achar **+ NOVA GAVETA**. Apagar uma gaveta não desinstala nada.
- **SYS.THEME** (CFG → Temas, ou segure ACCESS ALL): 13 temas prontos (incluindo RECYCLE BIN, LCD 2013,
  OMEGA TERMINAL, DEAR OS, DEX.EXE e PIXEL GLASS) + salvar o tema atual com nome.
- **Fotos**: ENQUADRAR (arrastar, pinça/slider de zoom, girar 90°, espelhar); efeitos novos VHS, HOLOGRAMA,
  TÉRMICA, MATRIX e SCANNER; movimento KEN BURNS ou RESPIRAR.
- **Surpresas**: toque duplo no relógio = Sandevistan; segure o terminal = minijogo Breach Protocol;
  CFG → Nome do netrunner.

### Novidades da v1.7.1
- Cada comida tem modelo próprio na mão dela; o drink tem a cor do favorito.
- Corrida refeita, cambalhota no segundo pulo e colisão nova na Fuga na laje. Pega-lanche com setinhas e cesta.

### Novidades da v1.7
- **Mais de 500 falas**, por horário, dia da semana, datas, fome, sono, carência, atenção, bateria, roupa, comida e música. Palavrão só na janelinha.
- **Animação mais lisa**: até 30 quadros por segundo, cabelo e casaco com balanço próprio, piscada em três tempos, boca mexendo ao falar.
- **13 manias** quando está à toa e variações de tchau, bronca, festa, cansaço e dança. Fluidez ajustável no menu dela.

### Novidades da v1.6 (segure a janelinha da Sexta pra abrir o menu)
- **Geladeira**: a comida agora acaba. Uma compra grátis por dia; o resto vem dos minigames.
- **Minigames**: Pega-lanche, Fuga na laje e o Breach Protocol, todos pagam em comida.
- **Fuga**: uns 2 dias sem mexer com ela e ela some, deixa bilhete e cobra resgate. Bilhetes vão pro álbum.
- **Guarda-roupa**: uniforme, moletom, pijama e look de sexta, à mão ou no automático.
- **Dança** com qualquer música tocando, comemora sexta-feira e o seu aniversário.

### Novidades da v1.5
- **SEXTA.LIVE**: a Sexta mora numa janelinha no canto de cima. Cabeça = cafuné, mão = toca aqui, resto = bronca.
  RANGO, DRINK e FAXINA cuidam dela. O carregador é a cama.
- **Tela de bloqueio**: segure a janelinha (ou CFG → Sexta) → "Colocar na tela de bloqueio". É a mesma Sexta nos dois lugares.
- Foto 01, HP e relógio foram pra direita. Pra voltar ao layout antigo: CFG → Efeitos e animações → desligue "Janelinha da Sexta".

## Observação
A partir da v1.2.1 o APK é assinado com uma chave fixa (`app/hexcore.keystore`, a mesma do HexCore).
Quem tem a v1.2.1 ou mais nova atualiza instalando por cima. Vindo de uma versão anterior, desinstale uma última vez.
