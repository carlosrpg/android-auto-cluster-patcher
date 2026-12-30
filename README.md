# Android Auto no painel do Jaecoo 7

[Página com instalador](https://carlosrpg.github.io/android-auto-cluster-patcher/) · [English page](https://carlosrpg.github.io/android-auto-cluster-patcher/en/) · [Última versão](https://github.com/carlosrpg/android-auto-cluster-patcher/releases/latest)

Transforma o receptor de Android Auto que já vem no Jaecoo 7 em um app comum que também desenha no painel de instrumentos.

*Turns the Jaecoo 7's own Android Auto receiver into an ordinary app that also draws on the instrument cluster. The English page above explains the features, limits and setup.*

> **O APK pronto está na release.** Ele contém código da montadora, mas não as chaves dela para o Android Auto: o app as lê do original, que continua no carro. Para gerar o seu, copie o original do seu carro e use este repositório.

## O que muda

- O celular manda um segundo mapa, em 1920 × 720, para o painel.
- Um botão na barra do Android Auto permite ou nega o painel. Se outro app abrir por cima, o Android Auto sai e não insiste: o botão o traz de volta.
- Outro botão alterna entre tela cheia e a barra inferior do carro sempre visível. A troca reconecta o celular.
- Roda sem privilégios de sistema, ao lado do original, que é só desativado.
- Velocidade, marcha, freio de estacionamento e GPS vão para o celular. O app não escreve nada no veículo.

## O que foi testado

Um Jaecoo 7 (Desay SV, firmware SOP6) e um Pixel 10a.

| | |
|---|---|
| Conexão sem fio, central e painel | Testado |
| Botões do painel e da tela cheia, e saída quando o Waze abre por cima | Testado |
| Conexão por cabo USB | Não testado |
| Som, microfone e chamadas | Não testado |
| Reconexão depois de desligar o carro | Não testado |

As demais limitações estão na [página](https://carlosrpg.github.io/android-auto-cluster-patcher/#limites).

## Gerar o seu APK

Você precisa de:

- JDK 17 ou mais novo e Python 3;
- Android SDK com um `platforms;android-*` e um `build-tools`;
- [apktool](https://apktool.org) 3.x, em `tools/apktool.jar` ou apontado por `APKTOOL`;
- no Windows, Git Bash.

1. Copie o app original do carro, pela página ou por adb:
   ```
   adb pull /product/app/SVAndroidAuto/SVAndroidAuto.apk
   ```
2. Gere:
   ```
   bash patch.sh SVAndroidAuto.apk
   ```
3. Instale pela [página](https://carlosrpg.github.io/android-auto-cluster-patcher/#setup-section), que também concede as permissões, salva os dados do carro e troca entre os dois apps.

A primeira execução cria `my.keystore`. Guarde o arquivo: só a mesma chave atualiza o app no carro.

## Voltar ao original

Pela página, ou:

```
adb shell pm enable --user 0 com.google.android.projection.sink
adb shell pm disable-user --user 0 com.carlosrpg.autosink
```

## Como está organizado

| Pasta | Conteúdo |
|---|---|
| `patch.sh` | Decodifica, modifica, recompila e assina |
| `tools/apply.py` | As modificações. Para com um erro se não achar o que espera |
| `src/` | O código novo: painel, botões, dados do carro, áudio, Wi-Fi |
| `smali/` | O formato de vídeo do painel |
| `stubs/` | Só para compilar `src/`; não vão para o APK |
| `docs/` | A página. `docs/car-setup.sh` é gerado por `docs/installer/build-installer.sh` |

Cada merge no `main` publica uma release com o APK assinado e o zip do projeto, como versão `0.3.<commits do main>`. O número em `patch.sh` vale só para o APK gerado em casa.

## Aviso

Projeto independente, sem ligação com Google, Jaecoo, Chery ou Desay SV. Android Auto é marca da Google LLC. Configure com o carro parado. Use por sua conta e risco.
