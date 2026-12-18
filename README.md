<h3 align="center"><img width="160" alt="Ícone do Gym Sets" src="https://github.com/user-attachments/assets/470dd39b-c745-4811-a9c3-84958e1644d1" /></h3>

<h1 align="center">Gym Sets</h1>

<p align="center">
  <b>Timer de séries e descanso para Wear OS, que também lembra quais músculos você treinou e quando.</b>
</p>

<p align="center">
  <a href="#-como-funciona">Como funciona</a> •
  <a href="#-funcionalidades">Funcionalidades</a> •
  <a href="#-instalação">Instalação</a> •
  <a href="#%EF%B8%8F-arquitetura">Arquitetura</a> •
  <a href="#-testes">Testes</a>
</p>

<p align="center">
  <img src="docs/media/daily-plan.gif" width="240" alt="Escolhendo os músculos do dia" />
  &nbsp;
  <img src="docs/media/start-workout.gif" width="240" alt="Escolhendo o músculo do bloco e iniciando o timer" />
  &nbsp;
  <img src="docs/media/rest-timer.gif" width="240" alt="Contagem do descanso entre séries" />
</p>

Gym Sets roda direto no relógio. Você escolhe quantas séries vai fazer e quanto tempo quer descansar, aperta play e o relógio conta o descanso, vibra quando é hora da próxima série e avança o contador sozinho. Cada bloco fica registrado no músculo que você treinou, então o app sabe o que está em dia e o que ficou para trás, e sugere isso na hora de montar o treino seguinte.

Tudo fica salvo no relógio. Não precisa de celular, conta ou internet.

## 🏋️ Como funciona

### 1. Plano do dia

Na primeira vez que você abre o app no dia, ele pergunta **"Training today?"**. A lista começa pelos músculos treinados há mais tempo, e cada um tem uma bolinha colorida:

| Cor | Significado |
| --- | --- |
| 🟢 Verde | treinado nos últimos 3 dias |
| 🟠 Laranja | de 4 a 6 dias atrás |
| 🔴 Vermelho | 7 dias ou mais, ou nunca treinado |

Marque o que vai treinar e toque em **Done**. Se for dia de descanso, toque em **Skip** e o app não pergunta de novo até amanhã.

<p align="center">
  <img src="docs/media/daily-plan.png" width="220" alt="Tela Training today?" />
  &nbsp;
  <img src="docs/media/daily-plan.gif" width="220" alt="Marcando Chest, Shoulders e Triceps" />
</p>

### 2. Músculo do bloco

Um bloco é uma sequência de séries do mesmo exercício. Antes de começar, o app pede o **músculo principal** (o botão fica âmbar até você escolher). Os músculos planejados para hoje aparecem primeiro, então normalmente basta um toque.

Depois vêm os **músculos secundários**, que são opcionais. Eles contam como meia série cada. Um supino, por exemplo, pode ter Chest como principal e Shoulders como secundário.

<p align="center">
  <img src="docs/media/setup.png" width="200" alt="Botão Choose muscle em âmbar" />
  &nbsp;
  <img src="docs/media/main-muscle.png" width="200" alt="Lista de músculo principal com os planejados primeiro" />
  &nbsp;
  <img src="docs/media/secondary-muscles.png" width="200" alt="Lista de músculos secundários" />
</p>

### 3. Séries e descanso

Gire os dois seletores para escolher as **séries** (1 a 20) e o **descanso** (0:00 a 3:00, de 5 em 5 segundos; o padrão é 3 séries de 1:00). Depois toque no play na borda da tela.

<p align="center">
  <img src="docs/media/setup-ready.png" width="220" alt="Chest +1, 3 séries, 0:10 de descanso" />
  &nbsp;
  <img src="docs/media/start-workout.gif" width="220" alt="Fluxo completo de configuração do bloco" />
</p>

### 4. Timer de descanso

O anel em volta da tela mostra o tempo que falta. Nos **últimos 10 segundos** tudo fica âmbar, para você já se posicionar. Quando o tempo acaba, o relógio vibra e passa para a próxima série.

- **Play/Pause:** botão da borda, ou dois toques em qualquer lugar da tela.
- **Pular série:** ⏭ avança direto para a próxima.
- **Reiniciar descanso:** ↻ aparece quando o timer está pausado.
- **Parar:** ⏹ encerra o bloco. As séries que você já fez continuam registradas.

O timer roda num serviço em primeiro plano, então continua contando com a tela apagada ou com outro app aberto. Quando o relógio entra em modo **always-on**, o app troca para uma tela preta e branca, sem animação, que gasta menos bateria.

<p align="center">
  <img src="docs/media/timer-running.png" width="200" alt="Timer rodando" />
  &nbsp;
  <img src="docs/media/timer-final-countdown.png" width="200" alt="Contagem final em âmbar" />
  &nbsp;
  <img src="docs/media/ambient.png" width="200" alt="Modo always-on" />
</p>

<p align="center">
  <img src="docs/media/rest-timer.gif" width="240" alt="Descanso de 10 segundos terminando e passando para a série 2" />
</p>

### 5. Fim do bloco

Ao terminar a última série, o bloco é salvo no histórico. Toque em **Start Again** para repetir o mesmo bloco (mesmos músculos, séries e descanso) ou em **Return to Start** para montar outro.

<p align="center">
  <img src="docs/media/workout-complete.png" width="220" alt="Workout Complete!" />
</p>

### 6. Histórico por músculo

Na tela inicial, deslize para a direita para abrir a página **Muscles**: ela mostra o que você já treinou hoje e o que está pendente. Em **Select** os músculos aparecem por região (parte de cima e de baixo do corpo) e por lado (frente e costas). Ao abrir um músculo você vê o volume da semana e cada dia em que ele foi treinado. Também dá para marcar um treino manualmente, se você treinou sem o relógio.

<p align="center">
  <img src="docs/media/muscles-page.png" width="200" alt="Página Muscles" />
  &nbsp;
  <img src="docs/media/muscle-groups.png" width="200" alt="Grupos da parte superior" />
  &nbsp;
  <img src="docs/media/muscle-history.png" width="200" alt="Histórico do peito" />
</p>

<p align="center">
  <img src="docs/media/muscle-history.gif" width="240" alt="Navegando até o histórico do peito" />
</p>

## ✨ Funcionalidades

- **Timer de descanso** com anel de progresso, contagem final em âmbar e vibração ao terminar
- **Séries e descanso configuráveis:** 1 a 20 séries, 0 a 3 minutos de descanso
- **Controles completos:** play/pause (inclusive com dois toques), pular série, reiniciar descanso, parar
- **Timer em segundo plano** com serviço em primeiro plano e notificação
- **Modo always-on** de baixo consumo durante o descanso
- **Plano do dia:** na primeira abertura, pergunta o que você vai treinar e sugere os músculos atrasados
- **12 grupos musculares**, organizados por região e por lado do corpo
- **Músculo principal e secundários** por bloco; secundários contam meia série
- **Histórico por músculo:** volume da semana e todos os dias treinados
- **Indicador de recência** (verde, laranja, vermelho) em todas as listas
- **Interface Wear Material 3:** botão na borda da tela, listas que se adaptam à tela redonda, navegação por deslize

## 🚀 Instalação

### Pré-requisitos

- Android Studio (versão recente) ou JDK 17 com o Android SDK
- Relógio com Wear OS 3 ou mais recente (API 30+), ou um emulador Wear OS

### Pelo Android Studio

1. Clone o repositório:
   ```bash
   git clone https://github.com/pheiterer/gym-sets-app.git
   ```
2. Abra a pasta no Android Studio e espere o Gradle sincronizar.
3. Escolha um relógio ou emulador Wear OS e clique em **Run**.

### Pela linha de comando

```bash
./gradlew assembleDebug
```

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Emulador

No Device Manager, crie um dispositivo da categoria **Wear OS** (por exemplo *Wear OS Large Round*) com uma imagem de sistema Wear OS. As capturas deste README foram feitas no Wear OS 5 (API 34).

## 🏗️ Arquitetura

O app segue MVVM com Jetpack Compose. Os ViewModels expõem `StateFlow`, as telas só observam e enviam eventos, e o timer em si vive num serviço em primeiro plano.

```
app/src/main/java/com/example/wearostrainingmanagement/
├── GymSetsApplication.kt         # Cria o AppContainer
├── di/
│   └── AppContainer.kt           # Dependências compartilhadas (MuscleRepository)
├── data/muscles/
│   ├── MuscleGroup.kt            # 12 grupos, com região e lado do corpo
│   ├── MuscleHistory.kt          # Séries por dia de cada músculo
│   ├── LastTrained.kt            # "Hoje", "3 dias atrás"... e a cor de recência
│   ├── DailyPlan.kt              # Músculos planejados para o dia
│   ├── MuscleRepository.kt       # Registra blocos, plano do dia e marcações manuais
│   └── MuscleStore.kt            # Persistência em SharedPreferences
├── presentation/
│   ├── MainActivity.kt           # Activity, modo always-on e permissão de notificação
│   ├── TimerViewModel.kt         # Estado do timer, séries e registro dos blocos
│   ├── MuscleViewModel.kt        # Estado do histórico e do plano do dia
│   ├── IdleNavigation.kt         # Navegação das telas antes do timer
│   ├── SetupScreen.kt            # Seletores de séries/descanso e botão de início
│   ├── DailyPlanScreen.kt        # "Training today?"
│   ├── TargetScreens.kt          # Músculo principal e secundários
│   ├── MuscleScreens.kt          # Página Muscles, regiões, grupos e histórico
│   ├── TimerScreens.kt           # Timer, tela always-on e tela de conclusão
│   └── theme/Theme.kt            # Tema Wear Material 3
└── service/
    └── TimerService.kt           # Serviço em primeiro plano: contagem, vibração e notificação
```

## 🧪 Testes

**Unitários** (`app/src/test`):
- `TimerViewModelTest`: contagem, pausa, pular série, reiniciar e registro dos blocos
- `MuscleViewModelTest`, `MuscleRepositoryTest`, `MuscleHistoryTest`: plano do dia, histórico e volume semanal
- `LastTrainedTest`, `MuscleStoreEncodingTest`: rótulos de recência e formato salvo

**Instrumentados** (`app/src/androidTest`):
- `TimerScreenTest`: fluxo de ponta a ponta na interface
- `DailyPlanTest`: plano do dia salvo e listado primeiro, e o Skip
- `TimerServiceTest`: serviço do timer
- `ListScrollTest`: rolagem das listas na tela redonda

```bash
./gradlew test
```

```bash
./gradlew connectedAndroidTest
```

O GitHub Actions roda os testes unitários em todo pull request para a `master`.

## 🔧 Tecnologias

- **Kotlin** e **Coroutines/Flow**
- **Jetpack Compose** com **Wear Compose Material 3** e **Wear Compose Navigation**
- **ViewModel** e **StateFlow** (MVVM)
- **Foreground Service** para o timer em segundo plano
- **AmbientLifecycleObserver** para o modo always-on
- **SharedPreferences** para o histórico, salvo só no relógio

## 📄 Licença

Distribuído sob a licença MIT. Veja [LICENSE](LICENSE).

## 🤝 Contribuindo

1. Faça um fork do projeto
2. Crie uma branch (`git checkout -b feature/minha-feature`)
3. Faça commit das mudanças
4. Abra um pull request

Encontrou um problema ou tem uma sugestão? Abra uma [issue](https://github.com/pheiterer/gym-sets-app/issues).
