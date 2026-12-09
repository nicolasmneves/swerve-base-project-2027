# FRC Base Robot Project 2027

Projeto base de **robô FRC** para o **SystemCore** (WPILib 2027), feito para servir como fundação sólida e reutilizável para as **próximas temporadas**. Este repositório foi pensado para ser **modular, escalável e fácil de manter**, usando o novo **Commands v3** da WPILib.

---

## Padrão de Commits

Este repositório segue um padrão simples de commits para manter o histórico organizado:

* `feat:` nova funcionalidade para o robô
* `chore:` nova pequena funcionalidade ou ajuste fino
* `fix:` correção de algum problema

---

## Visão Geral

Este projeto utiliza o **Commands v3** (o novo Command-Based de 2027), com foco em:

* Código limpo e organizado
* Separação clara de responsabilidades
* Facilidade para adicionar novos subsistemas e comandos
* Reutilização entre temporadas

Atualmente, o projeto já conta com:

* **Swerve Drive totalmente funcional** (utilizando **YAGSL** + **YAMS**)
* **Odometria** com pose do robô no campo
* **Drive To Pose funcionando** (movimento em linha reta até uma pose alvo)
* **Seguidor de trajetórias do Choreo** (feedforward do Choreo + PID de correção)
* **Modo direção (heading)**: o analógico direito aponta para onde a frente do robô deve olhar
* **Simulação física** do swerve

---

## Branches

Cada branch é esta base + **um** subsistema pronto, para juntar com `git merge` no começo da temporada:

| Branch | O que tem | Botões | ID CAN |
|---|---|---|---|
| `swerve-base` | swerve + odometria + Choreo | analógicos, LB, Menu | ver JSON |
| `elevator` | base + elevador | Y / B / A | 10 |
| `arm` | base + braço (pivot) | direcional cima / baixo / direita | 11 |
| `intake` | base + intake de rolete com sensor | RB, LT | 12 (sensor: DIO 0) |
| `shooter` | base + shooter (flywheel) | RT, X | 13 |

Os botões e IDs não se repetem, então dá para juntar várias branches sem conflito:

```powershell
git checkout -b robot-2028 elevator
git merge intake
git merge shooter
```

O `.gitattributes` faz o Git juntar sozinho o `Robot.java` e o `MainTeleop.java` (mantém as linhas dos dois lados). Normalmente só o `README.md` dá conflito.

---

## Arquitetura do Projeto

Em 2027 não existe mais `RobotContainer`: o `Robot` é o dono dos subsistemas, e cada **opmode** (`@Teleop` / `@Autonomous`) aparece na Driver Station e liga os botões ou a rotina dele.

```
Robot
 ├── Subsystems (Mechanism)
 │    └── SwerveSubsystem
 │
 ├── OpModes
 │    ├── teleop/   (MainTeleop)
 │    └── auto/     (ExampleChoreoAuto)
 │
 ├── Constants
 └── Util
```

### Por que Commands v3?

* Comandos escritos como **sequência normal de código** (coroutines), sem `andThen`/`alongWith` encadeados
* `await`, `awaitAll`, `awaitAny` e `wait` substituem os grupos de comandos
* Opmodes substituem o `SendableChooser` de autônomo
* Padrão oficial da WPILib para o SystemCore

---

## Estrutura de Pastas

### `src/main/deploy`

Contém arquivos de configuração utilizados no runtime do robô.

```
deploy/
 ├── choreo/                     # Trajetórias e config do Choreo
 │   ├── robo2027.chor
 │   ├── exampleOut.traj
 │   └── exampleBack.traj
 └── swerve/
     └── base/
         ├── modules/            # Configuração individual dos módulos
         │   ├── frontleft.json
         │   ├── frontright.json
         │   ├── backleft.json
         │   ├── backright.json
         │   ├── physicalproperties.json
         │   ├── pidfproperties.json
         │   └── pidfproperties_sim.json
         └── swervedrive.json
```

Esses arquivos permitem ajustes finos de **PID, geometria, motores e offsets** sem mexer no código Java.

---

### `src/main/java/frc/robot`

#### `subsystems/`

* **SwerveSubsystem.java**
  Responsável por todo o controle do drivetrain swerve:

  * Cinemática e odometria (YAGSL + YAMS)
  * `driveFieldOriented`, `stop`, `lock` (rodas em X), `zeroGyro`
  * `driveToPose(pose)` – vai até a pose e termina ao chegar
  * `followTrajectory(traj)` – segue uma trajetória do Choreo
  * `resetOdometry`, `getPose`

---

#### `opmodes/teleop/`

* **MainTeleop.java** – Pilotagem (o antigo `configureBindings`):

  * Analógico esquerdo: anda (field-oriented, relativo à aliança)
  * Analógico direito: aponta a frente do robô (ou gira, com `HEADING_MODE = false`)
  * **LB**: trava em X
  * **Menu**: zera o gyro

---

#### `opmodes/auto/`

* **ExampleChoreoAuto.java** – Autônomo de exemplo: segue `exampleOut`, espera 0,5 s e volta com `exampleBack`

---

#### `constants/`

* `Constants.java`

  * `OperatorConstants` – porta do controle, deadband, escalas, `HEADING_MODE`
  * `DrivebaseConstants` – PIDs e tolerâncias do Drive To Pose e do seguidor de trajetória
* Cada subsistema das outras branches tem o seu próprio arquivo (`ElevatorConstants`, `ArmConstants`...)

---

#### `util/`

* `AllianceUtil.java` – `isRed()`
* `ControllerUtil.java` – `rumble(controle, segundos)`

---

#### Arquivos principais

* `Robot.java` –

  * Inicialização dos subsistemas
  * Chama o `periodic()` de cada subsistema
  * Simulação
* `Main.java` – Entry point

---

## Drive To Pose

O comando **driveToPose** permite que o robô:

* Vá automaticamente até uma posição desejada
* Controle X, Y e rotação
* Termine sozinho quando chegar dentro da tolerância (5 cm / 5°)

Ideal para:

* Autônomos
* Alinhamento automático
* Ações assistidas no teleop

---

## Choreo

Substitui o PathPlanner (que ainda não tem versão para 2027), permitindo:

* Criação visual de trajetórias otimizadas
* Autos montados em código, bloco a bloco
* Espelhamento automático para a aliança vermelha

Arquivos ficam em:

```
src/main/deploy/choreo
```

Montando um autônomo, igual ao PathPlanner:

| PathPlanner | Commands v3 |
|---|---|
| bloco de Path | `coroutine.await(robot.drivebase.followTrajectory(traj));` |
| Named Command | `coroutine.await(command);` |
| Wait | `coroutine.wait(Seconds.of(0.5));` |
| Parallel Group | `coroutine.awaitAll(a, b);` |
| Deadline / Race Group | `coroutine.awaitAny(a, b);` |

---

## Robô Novo: O Que Trocar

1. **Swerve:** os JSON de `deploy/swerve/base` (IDs, CANcoders, offsets, redução, PIDs)
2. **Choreo:** abrir `robo2027.chor` no Choreo 2027 e ajustar o *Robot Config* (massa, redução, roda, módulos)
3. **Subsistemas:** IDs, reduções e posições em `constants/<Subsystem>Constants.java`, depois rodar o SysId
4. **Número da equipe:** `.wpilib/wpilib_preferences.json`

---

## Objetivo do Projeto

Este repositório foi criado para ser:

* Uma **base reutilizável** para futuras temporadas
* Fácil de adaptar a novos jogos
* Escalável conforme o robô evolui
* Um projeto de referência para a equipe

---

## Próximos Passos

* [ ] Estimação de pose com visão (AprilTags)
* [ ] Logs para análise depois das partidas
* [ ] Testar tudo no SystemCore de verdade
