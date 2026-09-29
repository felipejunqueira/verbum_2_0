# Estágio de Build
FROM mcr.microsoft.com/dotnet/sdk:10.0-alpine AS build
WORKDIR /src

# Copiar os arquivos de solução e projetos para restaurar as dependências
COPY ["Verbum.Api/Verbum.Api.csproj", "Verbum.Api/"]
COPY ["Verbum.Application/Verbum.Application.csproj", "Verbum.Application/"]
COPY ["Verbum.Domain/Verbum.Domain.csproj", "Verbum.Domain/"]
RUN dotnet restore "Verbum.Api/Verbum.Api.csproj"

# Copiar o código fonte e realizar o build
COPY . .
WORKDIR "/src/Verbum.Api"
RUN dotnet build "Verbum.Api.csproj" -c Release -o /app/build

# Publicar (Gerar versão final sem arquivos de dev)
FROM build AS publish
RUN dotnet publish "Verbum.Api.csproj" -c Release -o /app/publish /p:UseAppHost=false

# Estágio de Execução (Imagem leve Alpine)
FROM mcr.microsoft.com/dotnet/aspnet:10.0-alpine AS final
WORKDIR /app
EXPOSE 8080

# Boas práticas: rodar como usuário não-root
RUN adduser -D -u 1000 appuser \
    && chown -R appuser:appuser /app
USER appuser

COPY --from=publish /app/publish .
ENTRYPOINT ["dotnet", "Verbum.Api.dll"]
