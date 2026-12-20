#  Android-HPESpoofer

## 왜 이 모듈을 만들었냐?
학교 크롬북으로 트릭컬하려는데 어느 순간부터 키보드, 마우스가 작동하지 않음. 
PC클 출시 후 HPE로 스푸핑했는데, nosuchmethoderror로 크래시 발생함.
모듈 제작해서 120FPS, 키맵핑, 마우스 조작이 가능하게 되었음.

## 어떻게 쓰냐?
LSPosed(Xposed) 모듈임. 릴리즈에서 APK 받아서 설치하고,
LSPosed에서 모듈 켠 다음 범위(scope)에 타겟 앱 체크하고 앱 강제 종료 후 다시 실행하면 끝.

모듈 앱을 열면 설정 화면이 있음.
- 타겟 패키지: 한 줄에 하나. 여기 있는 앱에만 Build 값이 바뀜 (기본값은 트릭컬 리바이브)
- Build 필드: `FIELD=값` 형식. 기본값은 `MANUFACTURER=Google`, `BRAND=google`, `MODEL=HPE device`

범위에 들어간 모든 앱에는 HPE_EXPERIENCE 기능과 app-inputmapping 라이브러리가 보임.

## 꼭 크롬북 ARCVM만 됨?
ㄴㄴ, 폰에서도 잘 쓰고 있음.

## 빌드
`./gradlew assembleRelease` (JDK 17+, Android SDK 필요)

릴리즈 APK 서명은 GitHub secrets로 함: `KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`.
없으면 임시 debug 키로 서명되니까, 업데이트 설치하려면 꼭 설정할 것.

## Magisk/Zygisk 모듈은?
`main` 브랜치(v1.x)에 있음.
