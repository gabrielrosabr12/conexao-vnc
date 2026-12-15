# Seletor Dinâmico de Conexão VNC (`AbrirConexaoVnc`)

Utilitário desktop em **Java** com interface gráfica leve (`javax.swing.JOptionPane`) criado para agilizar o acesso remoto via **VNC** em ambientes corporativos com múltiplas sub-redes (Escritório e Filiais).

Em vez de editar manualmente arquivos `.vnc` a cada acesso, o programa lê um arquivo modelo embutido no `.jar`, monta o endereço IP dinamicamente com base na escolha do usuário, gera um arquivo temporário com o campo `host=` atualizado, abre o cliente VNC padrão do sistema operacional e permite salvar conexões recorrentes com apelidos amigáveis.

---

## Funcionalidades

- **Seleção rápida de ambiente:**
  - **Escritório:** monta automaticamente o host no padrão `172.20.153.<IP_DA_MAQUINA>`.
  - **Filial:** monta automaticamente o host no padrão `172.21.<NUMERO_DA_FILIAL>.<IP_DA_MAQUINA>`.
  - **Rede salva:** lista todas as conexões salvas anteriormente na pasta `conexoes_salvas/` pelo apelido e abre a escolhida com um clique.
- **Modelo embutido no `.jar`:** lê `/conexao.vnc` diretamente dos recursos internos do pacote, dispensando arquivos de modelo soltos na pasta de execução.
- **Execução limpa via arquivo temporário:** cria um `.vnc` temporário no diretório temporário do sistema operacional, abre com o visualizador padrão (`Desktop.getDesktop().open`) e remove o temporário ao finalizar.
- **Favoritos com apelido:** após abrir a sessão, permite salvar a configuração atual em `conexoes_salvas/<apelido>.vnc` para reutilização futura.

---

## Pré-requisitos

- **Java Development Kit (JDK) 11 ou superior** instalado e configurado no `PATH` (para compilar e executar).
- Um **cliente VNC** (como TightVNC, UltraVNC ou RealVNC) instalado e associado à extensão `.vnc` no sistema operacional.

---

## Segurança e Boas Práticas (Antes de Compilar)

> **Atenção:** Nunca versione sua senha real no GitHub ou em repositórios públicos.

O repositório inclui apenas um arquivo de exemplo (`conexao.vnc.example`) com senha fictícia. Antes de gerar o `.jar` para uso interno:

1. Copie `conexao.vnc.example` para `conexao.vnc` na raiz do projeto.
2. Preencha o campo `password=` no arquivo `conexao.vnc` com a senha real do seu ambiente.
3. Certifique-se de que `conexao.vnc` e `conexoes_salvas/` estejam listados no `.gitignore` para não serem enviados em commits futuros.

---

## Estrutura Sugerida do Projeto

```text
.
├── AbrirConexaoVnc.java     # Código-fonte principal
├── conexao.vnc.example      # Modelo seguro para versionamento no Git
├── .gitignore               # Ignora binários, .jar e arquivos .vnc com senha
├── README.md                # Documentação do projeto
└── conexoes_salvas/         # Criada automaticamente ao salvar favoritos (ignorada no Git)
```

---

## Como Compilar e Gerar o `.jar` Executável

Abra o terminal na pasta raiz do projeto (onde está o `AbrirConexaoVnc.java` e o seu `conexao.vnc` configurado) e siga os passos abaixo:

### 1. Compilar o código Java

```bash
javac -encoding UTF-8 AbrirConexaoVnc.java
```

### 2. Criar o arquivo de manifesto (`manifest.txt`)

Crie um arquivo chamado `manifest.txt` com o seguinte conteúdo (lembre-se de deixar uma quebra de linha em branco no final do arquivo):

```text
Main-Class: AbrirConexaoVnc

```

### 3. Empacotar `.class` e `conexao.vnc` dentro do `.jar`

```bash
jar cfm AbrirConexaoVnc.jar manifest.txt *.class conexao.vnc
```

Após esse passo, o arquivo `AbrirConexaoVnc.jar` estará pronto e já conterá o `conexao.vnc` embutido internamente.

---

## Como Usar

1. Dê um duplo clique em `AbrirConexaoVnc.jar` ou execute via terminal:
   ```bash
   java -jar AbrirConexaoVnc.jar
   ```
2. Na janela inicial, escolha uma das opções:
   - **Escritório:** informe apenas o último octeto (IP da máquina). Exemplo: digitar `111` gera `172.20.153.111`.
   - **Filial:** informe o número da filial e o IP da máquina. Exemplo: filial `12` e máquina `3` gera `172.21.12.3`.
   - **Rede salva:** selecione um dos apelidos já salvos na lista para abrir imediatamente.
3. O visualizador VNC padrão será aberto com a configuração gerada.
4. Na janela de controle da sessão, clique em **Salvar com apelido** caso queira guardar esse acesso na pasta `conexoes_salvas/` (ex.: `Caixa 01`, `Gerencia Filial 12`) ou em **Não salvar** para encerrar.

---

## Formato do Modelo (`conexao.vnc.example`)

```ini
[connection]
host=172.20.153.111
port=5900
password=SUA_SENHA_AQUI
[options]
use_encoding_1=1
copyrect=1
viewonly=0
fullscreen=0
8bit=0
shared=1
belldeiconify=0
disableclipboard=0
swapmouse=0
fitwindow=1
cursorshape=1
noremotecursor=0
preferred_encoding=7
compresslevel=-1
quality=6
localcursor=1
scale_den=225
scale_num=196
local_cursor_shape=1
```

---

## Solução de Problemas Comuns

- **Erro `Recurso não encontrado dentro do .jar: /conexao.vnc`:** o arquivo `conexao.vnc` não foi incluído na raiz do `.jar` durante o comando `jar cfm`. Refaça o empacotamento garantindo que `conexao.vnc` esteja na mesma pasta dos `.class` e listado no comando.
- **O arquivo `.vnc` não abre automaticamente:** verifique se há um cliente VNC instalado e configurado como aplicativo padrão para arquivos `.vnc` no Windows (*Configurações > Aplicativos > Aplicativos padrão > Escolher padrões por tipo de arquivo*).
- **Acentuação quebrada ao compilar:** utilize sempre a flag `-encoding UTF-8` no `javac`.
