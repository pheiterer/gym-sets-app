<h3 align="center"><img width="221" height="248" alt="imagem_2025-08-26_200224836 (1)" src="https://github.com/user-attachments/assets/470dd39b-c745-4811-a9c3-84958e1644d1" /></h3>

<h1 align="center">Gym Sets - Wear OS Training Timer</h1>

<p align="center">
  <a href="#-funcionalidades">Funcionalidades</a> •
  <a href="#-instalação">Instalação</a> •
  <a href="#%EF%B8%8F-arquitetura-do-projeto">Arquitetura do Projeto</a> •
  <a href="#-testes">Testes</a> •
  <a href="#-funcionalidades">Funcionalidades</a>
</p>      


Um aplicativo Wear OS intuitivo e eficiente para gerenciamento de intervalos de descanso durante treinos. Desenvolvido especialmente para smartwatches, oferece uma experiência otimizada para acompanhar suas séries de exercícios.

## ✨ Funcionalidades

### 🎯 Configuração de Treino
- **Seletor de Séries:** Configure de 1 a 20 séries para seu treino
- **Tempo de Descanso:** Ajuste o tempo de descanso de 0 a 3 minutos (intervalos de 5 segundos)
- **Interface Intuitiva:** Navegação por páginas com indicadores visuais

### ⏱️ Timer Avançado
- **Timer Visual:** Barra de progresso circular mostrando o tempo restante
- **Controles Completos:** Play, pause, stop e pular série
- **Reset Rápido:** Botão para reiniciar o tempo de descanso atual
- **Contador de Séries:** Visualização clara da série atual e total

### 📱 Interface Otimizada para Wear OS
- **Always-On Display:** Modo ambiente que mantém informações essenciais visíveis
- **Controle por Toque:** Interface responsiva otimizada para telas pequenas
- **Duplo Toque:** Funcionalidade para iniciar/pausar o timer
- **Design Material:** Interface moderna seguindo as diretrizes do Material Design

### 🔔 Feedback Tátil e Visual
- **Vibração:** Notificação háptica quando o timer termina
- **Notificações:** Sistema de notificações em segundo plano
- **Estados Visuais:** Diferentes telas para cada fase do treino (configuração, descanso, concluído)

### ⚡ Funcionalidades Avançadas
- **Serviço em Background:** Timer continua funcionando mesmo quando o app não está em foco
- **Controle de Permissões:** Gerenciamento inteligente de permissões necessárias
- **Tela de Conclusão:** Interface dedicada ao final do treino com opções de reiniciar

## 🚀 Instalação

### Pré-requisitos
- Android Studio (versão mais recente)
- SDK Android com suporte ao Wear OS
- Dispositivo Wear OS ou emulador configurado

### Passos de Instalação

1. **Clone o repositório:**
   ```bash
   git clone https://github.com/pheiterer/gym-sets-app.git
   ```

2. **Abra no Android Studio:**
   - Abra o projeto na versão mais recente do Android Studio
   - Aguarde a sincronização do Gradle

3. **Compile o projeto:**
   - Clique em `Build > Make Project` ou use `Ctrl+F9`

4. **Execute no Wear OS:**
   - Selecione um dispositivo Wear OS ou emulador
   - Clique no botão "Run" ou use `Shift+F10`

### Configuração do Emulador
Para testar sem um dispositivo físico:
1. No AVD Manager, crie um novo dispositivo virtual
2. Selecione um template de Wear OS
3. Configure as especificações conforme necessário

## 🏗️ Arquitetura do Projeto

### Estrutura de Pastas
```
app/
├── src/main/java/com/example/wearostrainingmanagement/
│   ├── presentation/          # Interface do usuário
│   │   ├── MainActivity.kt    # Activity principal
│   │   ├── TimerViewModel.kt  # Lógica do timer
│   │   ├── NumberPicker.kt    # Tela de configuração
│   │   ├── ActivityPhase.kt   # Estados da aplicação
│   │   └── TimerState.kt      # Estados do timer
│   ├── service/              # Serviços em background
│   │   └── TimerService.kt   # Serviço do timer
│   └── theme/                # Tema da aplicação
├── src/androidTest/          # Testes instrumentados
└── src/test/                 # Testes unitários
```

### Componentes Principais

#### 🎮 TimerViewModel
- Gerencia o estado do timer e das séries
- Controla a lógica de progressão entre séries
- Implementa padrão MVVM com StateFlow/SharedFlow

#### 📱 MainActivity
- Activity principal com suporte a Always-On Display
- Gerencia diferentes telas do aplicativo
- Implementa feedback háptico e visual

#### 🔧 TimerService
- Serviço foreground para timer em background
- Gerencia notificações persistentes
- Mantém o timer funcionando independente da UI

#### 🎯 NumberPicker
- Interface de configuração com pickers rotativos
- Navegação horizontal entre configurações
- Validação de valores de entrada

## 🧪 Testes

O projeto inclui testes abrangentes:

### Testes Unitários (`TimerViewModelTest.kt`)
- Validação da lógica do timer
- Testes de transição de estados
- Verificação de funcionalidades como skip e reset

### Testes de Interface (`TimerScreenTest.kt`)
- Testes end-to-end da interface
- Validação de interações do usuário
- Verificação de navegação entre telas

### Executar Testes
```bash
# Testes unitários
./gradlew test

# Testes instrumentados
./gradlew connectedAndroidTest
```

## 💡 Funcionalidades

### Configuração Inicial
1. **Abra o aplicativo** no seu smartwatch Wear OS
2. **Configure as séries** usando o seletor rotativo (1-20 séries)
3. **Deslize para a esquerda** para configurar o tempo de descanso
4. **Ajuste o tempo** de 0 a 180 segundos em intervalos de 5s
5. **Pressione Play** para iniciar o treino

### Durante o Treino
- **Play/Pause:** Toque no botão principal ou dê um duplo toque na tela
- **Reset:** Reinicie o tempo de descanso atual
- **Skip:** Pule para a próxima série
- **Stop:** Termine o treino completamente

### Modo Always-On
- O aplicativo funciona no modo sempre ativo
- Informações essenciais permanecem visíveis mesmo quando o punho está abaixado
- Interface otimizada para economia de bateria

## 🔧 Tecnologias Utilizadas

- **Kotlin** - Linguagem principal
- **Jetpack Compose** - Interface moderna e declarativa
- **Wear Compose** - Componentes específicos para Wear OS
- **ViewModel & StateFlow** - Arquitetura MVVM reativa
- **Coroutines** - Programação assíncrona
- **Foreground Service** - Timer em background
- **Ambient Mode** - Always-on display

## 📄 Licença

Este projeto está licenciado sob a Licença MIT - veja o arquivo [LICENSE](LICENSE) para detalhes.

## 🤝 Contribuindo

Contribuições são bem-vindas! Para contribuir:

1. Faça um fork do projeto
2. Crie uma branch para sua feature (`git checkout -b feature/AmazingFeature`)
3. Commit suas mudanças (`git commit -m 'Add some AmazingFeature'`)
4. Push para a branch (`git push origin feature/AmazingFeature`)
5. Abra um Pull Request

## 📞 Suporte

Se você encontrar algum problema ou tiver sugestões:
- Abra uma [issue](https://github.com/pheiterer/gym-sets-app/issues)
- Entre em contato através do GitHub

---

**Desenvolvido para facilitar seus treinos! 💪**
