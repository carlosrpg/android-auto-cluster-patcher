.class public final Lcom/desaysv/auto/projection/repository/config/ClusterVideoConfig;
.super Lcom/desaysv/auto/projection/repository/config/DefaultVideoConfig;
.source "ClusterVideoConfig.java"


# direct methods
.method public constructor <init>()V
    .locals 2

    new-instance v0, Lcom/desaysv/auto/projection/repository/config/ClusterVideoInfo;

    invoke-direct {v0}, Lcom/desaysv/auto/projection/repository/config/ClusterVideoInfo;-><init>()V

    invoke-direct {p0, v0}, Lcom/desaysv/auto/projection/repository/config/DefaultVideoConfig;-><init>(Lcom/desaysv/auto/projection/repository/config/IVideoInfo;)V

    return-void
.end method
