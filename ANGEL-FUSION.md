# Angel Optimizer TV · Integração 0.4.8-angel3

A tela principal é o Angel Optimizer TV original **2.0.3**, com as abas Início, TV, Temas e Ajustes. A limpeza, a personalização, os complementos e a restauração de Clean Your TV v0.4.8 (af98972) são ferramentas acessíveis nessas mesmas abas, sem perfis separados.

- Português do Brasil é o padrão mesmo se o celular estiver em outro idioma. O seletor de idioma original continua em Ajustes.
- Preservados: descoberta de TVs, conexão direta e pareamento por código do Angel, métricas de RAM/CPU/armazenamento, consumo de RAM por processo, inventário e gerenciamento de apps, testes de rede, restauração, perfis de animação e o launcher opcional Angel Home. O launcher empacotado veio da base 2.0.3.
- As ferramentas de limpeza usam o fluxo autenticado do Clean Your TV. Depois da configuração, **Usar TV vinculada** permite reutilizar essa sessão nas ferramentas do Angel. Nas TVs que só oferecem pareamento por código, as ferramentas originais usam esse modo; a limpeza guiada do Clean Your TV ainda depende do suporte à depuração clássica.
- As alterações reversíveis do Angel e as alterações da limpeza guiada mantêm seus pontos de restauração nas funções correspondentes. Nenhuma TV é alterada ao apenas abrir a tela inicial.
- São preservados os avisos, as licenças, os artefatos assinados do Clean Your TV e o código do launcher em `third_party/cleanyourtv`. A consulta de atualizações nessa seção se refere ao projeto original.

Compilação: SDK 37, JDK 21, Gradle 9.7.1, tarefa `./gradlew :app:assembleFullDebug`. É uma compilação de teste. Para atualizar uma instalação existente, use a mesma chave de assinatura dessa instalação.
