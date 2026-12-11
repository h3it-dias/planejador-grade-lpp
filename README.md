# Planejador Funcional de Grade Curricular

Trabalho Final de LPP (INF/UFG) - Paradigma Funcional em Java.

## Requisitos
Java (JDK) 17 ou superior. Nenhuma biblioteca externa.

## Compilar
Linux/macOS: `./compilar.sh`    Windows: `compilar.bat`

(ou diretamente: `javac -encoding UTF-8 -d out src/planejador/*.java`)

## Executar
    java -cp out planejador.Main dados/grade.csv dados/historico.txt validar
    java -cp out planejador.Main dados/grade.csv dados/historico.txt disponiveis
    java -cp out planejador.Main dados/grade.csv dados/historico.txt cadeia INF601
    java -cp out planejador.Main dados/grade.csv dados/historico.txt plano 320
    java -cp out planejador.Main dados/grade.csv dados/historico.txt ordem
    java -cp out planejador.Main dados/grade_invalida.csv dados/historico.txt validar

## Testes automatizados
    java -cp out planejador.Testes

## Arquivos
- `src/planejador/` - codigo-fonte
- `dados/grade.csv` - grade de exemplo (codigo;nome;carga;pre-requisitos)
- `dados/historico.txt` - disciplinas ja cursadas (um codigo por linha)
- `dados/grade_invalida.csv` - grade com erros, para testar a validacao
- `Relatorio_TF_LPP.docx` - documento descritivo do trabalho
