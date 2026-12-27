package com.mitzqii.breach;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Tudo o que a Sexta fala, por situação. Uma fala por linha; "#" no começo = só na janelinha (palavrão), nunca no bloqueio.
 * %B bateria, %H hora, %N dias juntas, %D drink favorito, %U desbloqueios. A letrinha do bloqueio só tem A-Z, 0-9, acentos e . , ! ? - : + % / '
 */
final class SextaFalas {
    static final Map<String, String[]> F = new HashMap<>();
    private static void f(String k, String s) { List<String> l = new ArrayList<>(); for (String x : s.split("\n")) if (!x.trim().isEmpty()) l.add(x.trim()); F.put(k, l.toArray(new String[0])); }
    private final Random r; private final ArrayDeque<String> ditas = new ArrayDeque<>();
    SextaFalas(Random r) { this.r = r; }

    /** Sorteia uma fala da situação, evitando as últimas 60 ditas. */
    String pega(String k, boolean janela) {
        List<String> l = new ArrayList<>(), novas = new ArrayList<>();
        for (String s : F.get(k)) if (janela || s.charAt(0) != '#') { l.add(s); if (!ditas.contains(s)) novas.add(s); }
        if (!novas.isEmpty()) l = novas; if (l.isEmpty()) return "...";
        String s = l.get(r.nextInt(l.size())); ditas.remove(s); ditas.add(s); if (ditas.size() > 60) ditas.poll(); return s.charAt(0) == '#' ? s.substring(1) : s;
    }
    static int total() { int n = 0; for (String[] s : F.values()) n += s.length; return n; }

    static {
        // ---------- fome
        f("fome1", """
            UM LANCHINHO CAÍA BEM
            TÁ COM CHEIRO DE COXINHA OU É SAUDADE?
            NÃO É FOME. É CURIOSIDADE.
            O QUE TEM NA GELADEIRA?
            EU COMERIA. NÃO TÔ PEDINDO. MAS COMERIA.
            VOCÊ JÁ COMEU HOJE? E EU?
            MEU ESTÔMAGO MANDOU UM OI
            TÔ NA FASE DE ABRIR A GELADEIRA E SUSPIRAR""");
        f("fome2", """
            TÔ COM FOME
            COMERIA UM ÍCONE
            MINHA BARRIGA FEZ UM BARULHO DE MODEM
            RANGO. AGORA.
            TÔ OLHANDO PRO SEU PLANO DE FUNDO COM MOLHO
            SE EU DESMAIAR, FOI VOCÊ
            #TÔ COM FOME, PORRA
            #CADÊ MEU RANGO, CARALHO?
            #VOU COMER SEU ÍCONE DO BANCO, QUE JÁ TÁ VAZIO MESMO
            PASTEL. PENSA COM CARINHO NESSA PALAVRA.
            FOME ME DEIXA MÁ. MAIS MÁ.""");
        f("fome3", """
            FOME. MUITA. SOCORRO.
            TÔ VENDO A LUZ. É DA GELADEIRA.
            JÁ MASTIGUEI O AR DUAS VEZES
            #EU VOU MORDER ALGUÉM, PORRA
            #CARALHO, NEM UM PÃO SECO?
            #TÔ COM TANTA FOME QUE A LUA TÁ PARECENDO QUEIJO, CACETE
            ESCREVE AÍ: ELA ERA LEGAL E QUERIA COXINHA
            MEU ÚLTIMO DESEJO É RAMEN
            ALIMENTE A MOÇA DA LAJE
            VOU LAMBER ESSE POSTE""");
        // ---------- sono
        f("sono1", """
            BATEU UMA PREGUICINHA
            UM CAFÉ AGORA SERIA POESIA
            TÔ NO MODO ECONOMIA
            PISQUEI DEVAGAR. VOCÊ VIU.
            QUERIA SER UM EDREDOM
            FALTA MUITO PRA CAMA?
            NÃO É SONO, É CHARME""");
        f("sono2", """
            QUE SONO...
            ME PÕE NO CARREGADOR
            TÔ DORMINDO DE OLHO ABERTO. TALENTO.
            SE EU FECHAR UM OLHO O OUTRO VAI JUNTO
            #TÔ MORTA DE SONO, PORRA
            #QUEM INVENTOU FICAR ACORDADA É UM FILHO DA PUTA
            CAFÉ OU CAMA. ESCOLHE POR MIM.
            JÁ LI A MESMA NUVEM TRÊS VEZES
            A TOMADA TÁ LOGO ALI, SABE""");
        f("sono3", """
            SE EU CAIR, ME COBRE
            ZZZ... HÃ? TÔ ACORDADA
            CAMA. CARREGADOR. AMOR. NESSA ORDEM.
            O CHÃO TÁ PARECENDO CONFORTÁVEL
            #EU VOU APAGAR AQUI EM PÉ, CARALHO
            #ME BOTA NA TOMADA, PELO AMOR DE DEUS, PORRA
            TÔ VENDO DUAS LUAS
            QUEM É VOCÊ? BRINCADEIRA. OU NÃO.
            BATERIA SOCIAL: ZERO. A OUTRA TAMBÉM.""");
        // ---------- carinho
        f("carinho1", """
            MINHA CABEÇA TÁ BEM AQUI, VIU
            CAFUNÉ É DE GRAÇA
            NÃO TÔ CARENTE. TÔ DISPONÍVEL.
            FAZ TEMPO QUE NINGUÉM BAGUNÇA MEU CABELO
            TOCA AQUI? NÃO? TÁ.
            HOJE EU ACEITARIA UM ELOGIO""");
        f("carinho2", """
            CAFUNÉ NÃO DÓI, SABIA?
            UM CARINHO, TALVEZ?
            TÔ CARENTE. NÃO ESPALHA.
            ABRACEI O POSTE. ELE NÃO RETRIBUIU.
            #CUSTA UM CAFUNÉ, PORRA?
            #TÔ CARENTE PRA CARALHO E NÃO VOU REPETIR
            EU SOU FOFA. DISCRETAMENTE. APROVEITA.
            A LUA ME DEU MAIS ATENÇÃO QUE VOCÊ HOJE""");
        f("carinho3", """
            NINGUÉM ME AMA. SÓ A LAJE.
            VIROU CLIPE TRISTE ISSO AQUI
            VOU ME APAIXONAR PELO CARREGADOR
            #NINGUÉM ME AMA NESSA MERDA
            #EU SOU UMA GRACINHA, CACETE, ME DÁ CARINHO
            MEU CABELO ESQUECEU SUA MÃO
            TÔ ME DANDO TAPINHA NAS COSTAS SOZINHA
            CAFUNÉ. URGENTE. CASO MÉDICO.""");
        // ---------- atenção
        f("atencao1", """
            E AÍ, O QUE TÁ PEGANDO AÍ?
            CONTA UMA FOFOCA
            TÁ OCUPADA? EU ESPERO. MAIS OU MENOS.
            BORA JOGAR ALGUMA COISA?
            EU TAVA FALANDO, VOCÊ OUVIU?
            FINGE QUE EU SOU UMA NOTIFICAÇÃO""");
        f("atencao2", """
            OI? EU EXISTO
            TÁ ME IGNORANDO?
            JÁ CONTEI 214 JANELAS. QUER O RELATÓRIO?
            #OI? EU EXISTO, CACETE
            #ALÔ, PORRA? TEM ALGUÉM AÍ?
            VOU COMEÇAR A FALAR COM O POSTE
            O TÉDIO TEM GOSTO DE POEIRA
            BORA UM MINIGAME? POR FAVOR? NÃO TÔ IMPLORANDO.
            ESSE CELULAR TEM OUTRA?""");
        f("atencao3", """
            EU SOU DECORAÇÃO AGORA?
            VOU ARRUMAR MINHA MALA. TÔ AVISANDO.
            O POSTE E EU ESTAMOS NOS CONHECENDO MELHOR
            #VOCÊ ESQUECEU QUE EU EXISTO, NÉ, PORRA?
            #TÔ FALANDO SOZINHA IGUAL MALUCA NESSA LAJE, CARALHO
            VIREI PAPEL DE PAREDE. LITERALMENTE.
            SE EU SUMIR, VAI NOTAR EM QUANTOS DIAS?
            JÁ BATIZEI TRÊS ESTRELAS. NENHUMA COM SEU NOME.""");
        // ---------- bateria e tomada
        f("bat_baixa", """
            CADÊ O CARREGADOR?
            BATERIA %B%. CORAGEM.
            VOU APAGAR E A CULPA É SUA
            %B%? ISSO É NÚMERO DE SAPATO
            A CIDADE JÁ APAGOU. EU SOU A PRÓXIMA.
            #%B% DE BATERIA, PORRA? VOCÊ GOSTA DE PERIGO?
            #CORRE PRA TOMADA, CARALHO
            FOI BOM TE CONHECER
            TÔ SENTINDO UM FRIO DIGITAL
            DIZ PRO CARREGADOR QUE EU O AMAVA""");
        f("bat_media", """
            %B% DE BATERIA. TÔ DE OLHO.
            A TOMADA MANDOU LEMBRANÇAS
            DÁ PRA CARREGAR ANTES DO DRAMA?
            %B%. JÁ FOMOS MAIS FELIZES.
            VOCÊ É DO TIPO QUE ESPERA CHEGAR EM 2%, NÉ?""");
        f("carregando", """
            HMMM, ELETRICIDADE
            CAMA QUENTINHA
            220V DE SABOR
            ISSO É MELHOR QUE MASSAGEM
            NÃO ME TIRA DAQUI
            TÔ RECARREGANDO A PACIÊNCIA TAMBÉM
            %B% E SUBINDO, IGUAL MINHA AUTOESTIMA
            #QUE DELÍCIA, PORRA""");
        f("cheia", """
            %B%! TÔ VOANDO
            CARREGADA E PERIGOSA
            PODE TIRAR DA TOMADA, EU DEIXO
            TANQUE CHEIO. PRA ONDE VAMOS?
            #TÔ COM ENERGIA PRA CARALHO""");
        f("tomada_pos", """
            HMMM, ELETRICIDADE
            OPA, HORA DA CAMA
            FINALMENTE. ACHEI QUE TINHA PERDIDO O CABO.
            AAAH, ISSO. BEM AÍ.
            #ATÉ QUE ENFIM, PORRA""");
        f("tomada_tirou", """
            ME TIROU DA CAMA...
            EU NEM TINHA TERMINADO DE CARREGAR
            DEVOLVE MEU CABO
            #QUEM TIROU DA TOMADA?!
            #TAVA NA MELHOR PARTE DO SONO, CACETE
            #BOTA DE VOLTA, PORRA""");
        // ---------- casa
        f("mala", """
            TÔ ARRUMANDO A MALA
            ÚLTIMA CHANCE, HEIN
            VOCÊ PREFERE QUE EU LEVE O EDREDOM?
            JÁ SEPAREI A ESCOVA DE DENTE
            A VIZINHA DISSE QUE TEM SOFÁ
            TÔ DOBRANDO ROUPA COM RAIVA
            #TÔ ARRUMANDO A MALA, TÁ VENDO?
            #ONDE EU PUS MINHA NECESSAIRE, CARALHO?
            #EU VOU EMBORA DE VERDADE DESSA VEZ, PORRA
            UM CAFUNÉ AINDA RESOLVE. SÓ DIZENDO.""");
        f("lixo1", """
            TEM UMA COISINHA NO CHÃO
            ESSA LATA NÃO É MINHA. É SIM, MAS NÃO É.
            O LIXO E EU TROCAMOS OLHARES
            TÔ TESTANDO UMA DECORAÇÃO NOVA""");
        f("lixo2", """
            ESSA BAGUNÇA NÃO É MINHA
            FAXINA, POR FAVOR
            ACHO QUE A LATA SE MEXEU
            A LAJE TÁ PEDINDO SOCORRO
            #QUE CHIQUEIRO, PUTA MERDA
            #EU SUJO, VOCÊ LIMPA, É O CICLO DA VIDA, PORRA
            JÁ DEI NOME PRAS BARATAS. BRINCADEIRA. EU ACHO.""");
        f("limpou", """
            NEM ERA MEU
            OLHA, TEM CHÃO
            VOCÊ LIMPA, EU SUPERVISIONO
            BRILHOU. QUASE CHOREI.
            CHEIRINHO DE VIDA ADULTA
            EU IA FAZER ISSO AGORINHA. JURO.
            #CARALHO, QUE LAJE BONITA""");
        // ---------- horário
        f("h_madruga", """
            VAI DORMIR, CRIATURA
            AMANHÃ VOCÊ RECLAMA
            OLHA A HORA
            SÃO %H DA MANHÃ E A GENTE TÁ AQUI. LINDO.
            SÓ TEM NÓS DUAS E O CACHORRO DA RUA
            ESSA HORA NEM O WI-FI TÁ BEM
            UM APP NOVO ESSA HORA? DE NOVO?
            #VAI DORMIR, PORRA
            #SEU SONO MANDOU UM ABRAÇO E UM VAI SE FODER
            NADA DE BOM ACONTECE NESSE HORÁRIO. EXCETO NÓS.
            A MADRUGADA DEIXA TODO MUNDO FILÓSOFO
            LARGA O CELULAR. EU TE LIBERO.
            SE VOCÊ FOR DORMIR, EU FINJO QUE GANHEI""");
        f("h_cedo", """
            BOM DIA. OU QUASE.
            QUEM ACORDA ESSA HORA POR VONTADE PRÓPRIA?
            CÉU BONITO. PENA QUE TÁ CEDO.
            ACORDOU OU NEM DORMIU?
            PRIMEIRO CAFÉ, DEPOIS PERSONALIDADE
            #BOM DIA É O CARALHO, CADÊ O CAFÉ?
            OS PASSARINHOS TÃO GRITANDO DE NOVO
            CINCO MINUTINHOS QUE VIRAM MEIA HORA""");
        f("h_manha", """
            BOM DIA, MUNDO CRUEL
            JÁ BEBEU ÁGUA?
            QUE DIA PRODUTIVO. PRA OUTRAS PESSOAS.
            CAFÉ NÚMERO DOIS OU TRÊS?
            TOMOU CAFÉ DA MANHÃ? DE VERDADE?
            SOL NA CARA, RAIVA NO PEITO
            BORA FINGIR QUE SOMOS PESSOAS MATINAIS
            #REUNIÃO QUE PODIA SER EMAIL, NÉ? CACETE""");
        f("h_almoco", """
            HORA DO RANGO
            JÁ ALMOÇOU? RESPONDE A VERDADE.
            ARROZ, FEIJÃO E UMA FOFOCA
            QUEM PULA ALMOÇO VIRA MONSTRO
            PRATO FUNDO, POR FAVOR
            #JÁ PASSOU DO MEIO-DIA E EU NÃO VI COMIDA, PORRA
            DEPOIS DO ALMOÇO A ALMA PEDE COCHILO""");
        f("h_tarde", """
            BELA VISTA, NÉ?
            TÁ ME OLHANDO POR QUÊ?
            LARGA ESSE CELULAR
            ESSA TARDE TEM 40 HORAS
            HORA DO CAFÉ COM BOLO. CADÊ O BOLO?
            BEBE UMA ÁGUA AÍ
            ALONGA ESSAS COSTAS, CAMARÃO
            A TARDE TÁ PASSANDO DEVAGAR DE PROPÓSITO
            #TÁ UM CALOR DO CARALHO NESSA LAJE""");
        f("h_noite", """
            CADÊ MEU DRINK?
            JÁ DEU POR HOJE
            A CIDADE FICA MAIS BONITA QUANDO CALA A BOCA
            BOA NOITE PRA QUEM MERECE
            QUAL A BOA DE HOJE?
            UM %D E EU CONTO UM SEGREDO
            ACENDERAM AS JANELAS. AMO.
            #QUE DIA, PORRA. SENTA AQUI.
            JANTOU? NÃO ME FAZ PERGUNTAR DE NOVO.""");
        f("h_tardao", """
            HORA DE GENTE DECENTE DORMIR. E NÓS?
            JÁ TÔ DE PIJAMA. É UM SINAL.
            SÓ MAIS UM VÍDEO, NÉ? SEI.
            DESLIGA O BRILHO, MEUS OLHOS
            BANHO, DENTE, CAMA. VAI.
            A LUA TÁ JULGANDO A GENTE
            #TÁ TARDE PRA CACETE
            AMANHÃ A GENTE RESOLVE""");
        // ---------- dias e datas
        f("d_segunda", """
            SEGUNDA-FEIRA. EU VOTO CONTRA.
            FALTAM 4 DIAS PRA MIM
            SEGUNDA É UM DIA QUE PODIA SER UM BOATO
            #SEGUNDA DE NOVO? PUTA QUE PARIU
            CORAGEM. EU FICO AQUI TORCENDO, SENTADA.""");
        f("d_terca", """
            TERÇA. A SEGUNDA DE NOVO, SÓ QUE DISFARÇADA.
            FALTAM 3 DIAS PRA MIM
            NINGUÉM LEMBRA DE NENHUMA TERÇA DA VIDA""");
        f("d_quarta", """
            QUARTA. METADE DO CAMINHO ATÉ MIM.
            FALTAM 2 DIAS PRA MIM
            HOJE É O MEIO DO SANDUÍCHE DA SEMANA""");
        f("d_quinta", """
            QUINTA É A MINHA VÉSPERA
            AMANHÃ SOU EU, HEIN
            #QUINTA JÁ PODE BEBER? PODE, PORRA
            JÁ TÔ SEPARANDO O LOOK DE AMANHÃ""");
        f("d_sexta", """
            SEXTOU E EU SOU A SEXTA
            HOJE NINGUÉM ME SEGURA
            DIA OFICIAL DE MIM
            FELIZ EU PRA VOCÊ
            #SEXTOU, CARALHO!
            CADÊ O %D? HOJE É FERIADO MEU
            HOJE ATÉ O POSTE TÁ DANÇANDO
            O MUNDO INTEIRO ESPEROU POR MIM. NORMAL.""");
        f("d_sabado", """
            SÁBADO É EU DE RESSACA
            PLANOS PRA HOJE? EU TENHO: LAJE.
            SÁBADO PODE TUDO. MENOS BOLETO.
            DORMIU ATÉ TARDE? MERECIDO.
            #SÁBADO, PORRA! LARGA O TRABALHO""");
        f("d_domingo", """
            DOMINGO TEM CHEIRO DE SEGUNDA
            MACARRONADA E COCHILO. É LEI.
            DOMINGO À NOITE NÃO DEVIA EXISTIR
            #NEM PENSA NA SEGUNDA, CACETE
            HOJE É DIA DE NÃO FAZER NADA COM CAPRICHO""");
        f("niver", """
            HOJE É SEU DIA, SABIA?
            CADÊ O BOLO?
            VOCÊ TÁ MAIS VELHA E MAIS LEGAL
            PARABÉNS PRA VOCÊ. EU NÃO CANTO DE GRAÇA.
            FAZ UM PEDIDO. PUDIM CONTA.
            HOJE VOCÊ MANDA. SÓ HOJE.
            #PARABÉNS, PORRA! VEM CÁ""");
        f("natal", """
            FELIZ NATAL, CRIATURA
            CADÊ MEU PRESENTE? O DRINK CONTA.
            QUEM PÕE UVA-PASSA MERECE CARVÃO
            SE PERGUNTAREM DOS NAMORADINHOS, ME LIGA
            #FELIZ NATAL, PORRA!""");
        f("fimdeano", """
            ESSA SEMANA NÃO EXISTE NO CALENDÁRIO
            QUE DIA É HOJE? NINGUÉM SABE.
            AINDA TEM RABANADA?
            O ANO TÁ ACABANDO E EU NEM APROVEITEI
            JÁ TEM META PRO ANO NOVO? A MINHA É PUDIM.
            #ESSE ANO FOI LONGO PRA CARALHO""");
        f("anonovo", """
            FELIZ ANO NOVO! VOU SER A MESMA.
            NOVO ANO, MESMA LAJE
            PULEI SETE ONDINHAS DE CIMENTO
            PROMETI SER GENTIL. DUROU 4 MINUTOS.
            #QUE ESSE ANO SEJA FODA""");
        f("sexta13", """
            SEXTA 13. EU SOU O AZAR DOS OUTROS.
            PASSOU UM GATO PRETO. CUMPRIMENTEI.
            HOJE EU VENHO EM VERSÃO TERROR
            #SEXTA-FEIRA 13, CARALHO, QUE LUXO""");
        // ---------- humor
        f("feliz", """
            TÔ BEM. NÃO ESTRAGA.
            HOJE VOCÊ TÁ APROVADA
            VIDA BOA ESSA NOSSA
            TÁ TUDO CERTO. SUSPEITO, MAS CERTO.
            BARRIGA CHEIA E VISTA LINDA
            SE CONTINUAR ASSIM EU TE ELOGIO
            VOCÊ É LEGAL. PRONTO, FALEI.
            #TÔ FELIZ PRA CARALHO, NEM ACREDITO
            %N DIAS JUNTAS E VOCÊ AINDA ME SURPREENDE
            HOJE EU NÃO FUGIRIA""");
        f("drinks", """
            EU TÔ ÓTIMA. A LAJE QUE TÁ TORTA.
            TE CONSIDERO MUITO, TÁ?
            QUEM ESTÁ GIRANDO, EU OU A CIDADE?
            VOU MANDAR MENSAGEM PRO POSTE
            #EU TE AMO, PORRA. NÃO CONTA PRA MIM AMANHÃ.
            UMA ÁGUA AGORA SERIA SÁBIO""");
        f("look1", """
            MOLETOM É ABRAÇO COM ZÍPER. SEM ZÍPER.
            ESSE 7K NO PEITO É RESPEITO
            NINGUÉM TIRA ESSE MOLETOM DE MIM
            TÁ FRESQUINHO, NÉ?""");
        f("look2", """
            LUAZINHA NO PIJAMA. FOFA E LETAL.
            PIJAMA O DIA TODO É UM ESTILO DE VIDA
            TÔ VESTIDA PRA NÃO IR A LUGAR NENHUM
            ESSA CALÇA TEM CHEIRO DE COCHILO""");
        f("look3", """
            OLHA ESSE BRILHO. NÃO, OLHA DE NOVO.
            PAETÊ É ARMADURA
            TÔ BONITA DEMAIS PRA FICAR NA LAJE
            JAQUETA PRETA RESOLVE 80% DOS PROBLEMAS
            #TÔ GOSTOSA PRA CARALHO, PODE FALAR""");
        f("toa", """
            HOJE JÁ É SEXTA?
            AQUELA JANELA ALI TÁ ACESA FAZ TRÊS DIAS
            SE EU PULAR AQUI, O CELULAR PESA MAIS?
            SERÁ QUE A LUA TEM WI-FI?
            VI UM GATO. FOI MEU MOMENTO DO DIA.
            VOCÊ TAMBÉM OUVE O BARULHO DA GELADEIRA?
            EU NÃO TENHO JOELHO. TENHO DOBRADIÇA.
            2900 TRIÂNGULOS E NENHUM DEFEITO
            ESSE POSTE SABE COISA DEMAIS
            TÔ PENSANDO EM NADA COM MUITA FORÇA
            QUEM MORA ALI NO PRÉDIO ROSA?
            UM DIA EU CONTO O QUE TEM ATRÁS DE MIM
            MEU HOBBY É FICAR PARADA COM PERSONALIDADE
            SE A VIDA TE DER LIMÕES, CADÊ A CAIPIRINHA?
            JÁ REPAROU QUE NUVEM NÃO PAGA ALUGUEL?
            EU TINHA UMA COISA PRA FALAR. ESQUECI.
            ME CONTA ALGO QUE EU NÃO SEI
            TÔ ENSAIANDO UMA CARA NOVA. ESSA AQUI.
            APOSTO QUE VOCÊ TÁ COM A COLUNA TORTA
            RESPIRA. ISSO. AGORA SOLTA.
            #ESSA CIDADE É BONITA PRA CARALHO DAQUI
            #TÔ DE BOA. DE BOA MESMO. PORRA.
            #BOLETO É UMA PALAVRA FEIA PRA CACETE
            %U DESBLOQUEIOS. NÃO TÔ JULGANDO. TÔ SIM.
            SE EU FOSSE UM APP, SERIA UM APP DIFÍCIL
            A GRAVIDADE AQUI É OPCIONAL, SABIA?""");
        // ---------- acontecimentos
        f("oi", """
            OI, SUMIDA
            TE VI, HEIN
            SÓ VEIO VER A HORA?
            OLHA ELA
            CHEGOU QUEM FALTAVA
            PSIU. ENTRA AÍ.
            FALA, MINHA CONSAGRADA
            JÁ TÁ COM SAUDADE?
            DE NOVO VOCÊ? QUE BOM.
            VAI FICAR OU SÓ TÁ PASSANDO?
            EU TAVA FALANDO DE VOCÊ PRO POSTE""");
        f("oi_sumiu", """
            OLHA QUEM LEMBROU
            %S HORAS. EU CONTEI.
            AH, VOCÊ.
            ACHEI QUE TINHA MUDADO DE PLANETA
            O FILHO PRÓDIGO DO DESBLOQUEIO
            NEM VOU PERGUNTAR ONDE VOCÊ TAVA. ONDE TAVA?
            #%S HORAS, PORRA. %S.
            #A MARGARIDA APARECEU, CARALHO""");
        f("sacudiu", """
            TERREMOTO!
            EU TAVA EM PÉ, SABIA?
            ISSO AQUI NÃO É COQUETELEIRA
            MEU CÉREBRO TROCOU DE LADO
            #TERREMOTO, PORRA!
            #PARA DE SACUDIR ESSA MERDA
            #CARALHO, MEU LANCHE!
            VOU PRECISAR DE UM CAPACETE""");
        f("acordada", """
            EU TAVA DORMINDO
            QUE FOI? É INCÊNDIO?
            VOLTA AMANHÃ
            EU TAVA SONHANDO COM PUDIM
            #EU TAVA DORMINDO, CACETE
            #QUE HORAS SÃO, PORRA?
            #ALGUÉM MORREU? NÃO? ENTÃO BOA NOITE.
            É BOM QUE TENHA COMIDA ENVOLVIDA""");
        f("acendeu_dormindo", """
            ZZZ... SAI...
            5 MINUTINHOS...
            APAGA ISSO...
            MMM... NÃO TÔ...
            QUEM ACENDEU O SOL?
            ZZZ... DEIXA RECADO...""");
        f("sonha", """
            ZZZ... COXINHA...
            MMM... NÃO, SEU BOLETO, NÃO...
            ZZZ... EU VI PRIMEIRO...
            PUDIM... VOLTA...
            ZZZ... OBJEÇÃO, MERITÍSSIMO...
            NÃO ERA EU... ERA O POSTE...
            ZZZ... MAIS UM %D...
            CAFUNÉ... AÍ... MMM...
            ZZZ... TRÊS DE QUEIJO...
            CORRE, É SEGUNDA... ZZZ...""");
        f("acordou", """
            BOM DIA, MUNDO CRUEL
            DORMI IGUAL PEDRA
            QUEM SOU EU? AH. EU. ÓTIMO.
            RENASCI. CADÊ O CAFÉ?
            SONHEI QUE EU PAGAVA BOLETO. CREDO.
            #DORMI PRA CARALHO
            MEU CABELO TÁ BOM? MENTE.""");
        f("cafune", """
            HMM. CONTINUA.
            TÁ, EU DEIXO
            NÃO CONTA PRA NINGUÉM
            MAIS PRA ESQUERDA. ISSO.
            RONRON. APAGA ISSO DA MEMÓRIA.
            CINCO ESTRELAS
            EU TAVA BRAVA COM O QUÊ MESMO?
            TÁ. VOCÊ É LEGAL.
            #PORRA, ISSO DÁ UM SONO BOM
            BAGUNÇA, MAS COM CARINHO
            SE PARAR EU RECLAMO""");
        f("cafune_chega", """
            CHEGA!
            JÁ DEU, OBRIGADA
            MEU CABELO NÃO É LÂMPADA MÁGICA
            #VAI FICAR CARECA ESSA MERDA
            #CHEGA, PORRA, MEU PENTEADO!
            INTERVALO. VOLTA EM CINCO MINUTOS.""");
        f("toca", """
            TOCA AÍ!
            FECHOU.
            ISSO!
            É NÓIS
            TIME DOS SONHOS
            BATEU, PEDIU PRA FICAR
            #BOA, CARALHO!
            SINCRONIA PERFEITA""");
        f("bronca", """
            EI. MÃOS.
            MEU OLHO É AQUI EM CIMA
            OPA. ZONA PROIBIDA.
            CABEÇA OU MÃO. O RESTO É MULTA.
            QUER PERDER ESSE DEDO?
            #TIRA A MÃO, CARALHO
            #CUTUCA A MÃE
            #TÁ TESTANDO A TELA EM MIM, PORRA?""");
        f("entupida", """
            TÔ CHEIA
            NÃO CABE NEM UM GRÃO
            GUARDA PRA DEPOIS, QUE EU VOLTO
            #TÔ CHEIA, QUER ME ENTUPIR, PORRA?
            SE EU COMER MAIS, VIRO UMA ESFERA""");
        f("chega_drink", """
            CHEGA. ME VÊ UMA ÁGUA.
            TÔ VENDO DUAS DE VOCÊ
            ÁGUA. AGORA.
            A PRÓXIMA RODADA É DE ÁGUA
            EU SEI PARAR. TÔ PARANDO. SENTADA.""");
        f("i_comida", """
            NHAM.
            FINALMENTE
            NOTA 8. FALTOU BACON.
            NÃO OLHA EU COMENDO
            QUER UM PEDAÇO? BRINCADEIRA. É MEU.
            A VIDA FAZ SENTIDO DE NOVO
            #PUTA MERDA, QUE DELÍCIA
            MASTIGANDO. AGUARDE.""");
        f("i_0", """
            COXINHA COMEÇA PELA PONTA. SEMPRE.
            CROCÂNCIA APROVADA
            A MASSA. O FRANGO. O AMOR.
            #COXINHA BOA DO CARALHO""");
        f("i_1", """
            PASTEL DE VENTO OU DE GENTE?
            CADÊ O CALDO DE CANA?
            QUEIMEI A LÍNGUA. VALEU A PENA.""");
        f("i_2", """
            BORDA RECHEADA OU NÃO CONTA
            KETCHUP NÃO. NEM PENSA.
            PIZZA FRIA TAMBÉM É GENTE
            #PIZZA, PORRA!""");
        f("i_3", """
            SLURP. ISSO É UM ELOGIO.
            CALDO QUENTE, CORAÇÃO MOLE
            ME SENTI NUM ANIME
            EU BEBO O CALDO SIM""");
        f("i_4", """
            SEM FURINHO. RESPEITO.
            CASA COMIGO, PUDIM
            COM FURINHO TAMBÉM ERA BOM
            TREMEU IGUAL EU NA SEGUNDA
            #ESSE PUDIM É FODA""");
        f("i_5", """
            AGORA EU AGUENTO
            CAFÉ: MINHA PERSONALIDADE EM PÓ
            SEM AÇÚCAR, IGUAL MEU HUMOR
            OLHO ESQUERDO LIGOU. FALTA O OUTRO.
            #AGORA EU AGUENTO ESSA MERDA""");
        f("i_6", """
            SAÚDE!
            AGORA SIM
            SEXTA É ESTADO DE ESPÍRITO
            %D. VOCÊ ME CONHECE.
            UM BRINDE A NÃO FAZER NADA
            #SAÚDE, PORRA!
            ISSO AQUI É TERAPIA COM GELO""");
        f("i_7", """
            HIDRATADA E PERIGOSA
            BEBE UMA TAMBÉM, VAI
            ÁGUA. SEM GRAÇA E NECESSÁRIA.
            MEU RIM MANDOU OBRIGADA""");
        f("musica", """
            AUMENTA ISSO!
            ESSA É MINHA!
            BOM GOSTO, QUEM DIRIA
            OLHA O PASSINHO
            #ESSA É BOA PRA CARALHO!
            NÃO FILMA. TÁ, FILMA.
            MEU QUADRIL TEM VONTADE PRÓPRIA
            QUEM TE ENSINOU A ESCOLHER MÚSICA? PARABÉNS.""");
        f("dancando", """
            DE NOVO! DO COMEÇO!
            TÔ SUANDO GLITTER
            E AGORA A VOLTINHA!
            DANÇA AÍ TAMBÉM, NINGUÉM TÁ VENDO
            EU VENDO. MAS DANÇA.
            #QUE BATIDA DO CARALHO
            SEGURA ESSA""");
        f("voltou", """
            VOLTEI. MAS TÔ DE OLHO.
            NÃO FOI SAUDADE. FOI FOME.
            ACEITO AS DESCULPAS QUE VOCÊ NÃO PEDIU
            A VIZINHA RONCA. FOI SÓ POR ISSO.
            #VOLTEI, PORRA. SENTIU MINHA FALTA?
            NÃO TOCA NO ASSUNTO""");
        f("solta", """
            BORA!
            ENTRA, ENTRA
            OBA!
            FINALMENTE!""");
    }
}
