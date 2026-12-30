.class public final Lcom/desaysv/auto/projection/J7ClusterSwitch;
.super Ljava/lang/Object;
.source "J7ClusterSwitch.java"


# static fields
.field private static runtimeUp:Z


# direct methods
.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static toCenter()V
    .locals 1

    const/4 v0, 0x0

    invoke-static {v0}, Lcom/desaysv/auto/projection/J7ClusterSwitch;->sendArea(I)V

    return-void
.end method

.method public static toCluster(Landroid/content/Context;)V
    .locals 4

    invoke-static {}, Lcom/desaysv/ivi/vdb/client/VDBus;->getDefault()Lcom/desaysv/ivi/vdb/client/VDBus;

    move-result-object v0

    invoke-virtual {v0, p0}, Lcom/desaysv/ivi/vdb/client/VDBus;->init(Landroid/content/Context;)V

    sget-boolean v1, Lcom/desaysv/auto/projection/J7ClusterSwitch;->runtimeUp:Z

    if-nez v1, :cond_0

    const/4 v1, 0x0

    invoke-static {v1}, Lcom/desaysv/auto/projection/J7ClusterSwitch;->sendDisplayToCluster(Z)V

    const/4 v1, 0x1

    sput-boolean v1, Lcom/desaysv/auto/projection/J7ClusterSwitch;->runtimeUp:Z

    :cond_0
    const/16 v1, 0xa

    invoke-static {v1}, Lcom/desaysv/auto/projection/J7ClusterSwitch;->sendArea(I)V

    const/4 v1, 0x1

    invoke-static {v1}, Lcom/desaysv/auto/projection/J7ClusterSwitch;->sendDisplayToCluster(Z)V

    return-void
.end method

.method private static sendArea(I)V
    .locals 4

    new-instance v0, Lcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayArea;

    invoke-direct {v0}, Lcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayArea;-><init>()V

    invoke-virtual {v0, p0}, Lcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayArea;->setNaviDisplayArea(I)V

    const-string v1, "true"

    invoke-virtual {v0, v1}, Lcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayArea;->setNaviDisplayAreaResult(Ljava/lang/String;)V

    const v2, 0xb0326

    invoke-static {v2, v0}, Lcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayArea;->createEvent(ILcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayArea;)Lcom/desaysv/ivi/vdb/event/VDEvent;

    move-result-object v0

    invoke-static {}, Lcom/desaysv/ivi/vdb/client/VDBus;->getDefault()Lcom/desaysv/ivi/vdb/client/VDBus;

    move-result-object v1

    invoke-virtual {v1, v0}, Lcom/desaysv/ivi/vdb/client/VDBus;->set(Lcom/desaysv/ivi/vdb/event/VDEvent;)V

    return-void
.end method

.method private static sendDisplayToCluster(Z)V
    .locals 4

    new-instance v0, Lcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayCluster;

    invoke-direct {v0}, Lcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayCluster;-><init>()V

    const-string v1, "true"

    invoke-virtual {v0, v1}, Lcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayCluster;->setNaviFrontDeskStatus(Ljava/lang/String;)V

    if-eqz p0, :cond_0

    const-string v1, "true"

    goto :goto_0

    :cond_0
    const-string v1, "false"

    :goto_0
    invoke-virtual {v0, v1}, Lcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayCluster;->setDisplayCluster(Ljava/lang/String;)V

    const/4 v1, 0x0

    invoke-virtual {v0, v1}, Lcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayCluster;->setPerspective(I)V

    const-string v2, "false"

    invoke-virtual {v0, v2}, Lcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayCluster;->setPerspectiveResult(Ljava/lang/String;)V

    if-eqz p0, :cond_1

    const-string v1, "false"

    goto :goto_1

    :cond_1
    const-string v1, "true"

    :goto_1
    invoke-virtual {v0, v1}, Lcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayCluster;->setRequestDisplayNaviArea(Ljava/lang/String;)V

    const v2, 0xb0323

    invoke-static {v2, v0}, Lcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayCluster;->createEvent(ILcom/desaysv/ivi/vdb/event/id/carlan/bean/VDNaviDisplayCluster;)Lcom/desaysv/ivi/vdb/event/VDEvent;

    move-result-object v0

    invoke-static {}, Lcom/desaysv/ivi/vdb/client/VDBus;->getDefault()Lcom/desaysv/ivi/vdb/client/VDBus;

    move-result-object v1

    invoke-virtual {v1, v0}, Lcom/desaysv/ivi/vdb/client/VDBus;->set(Lcom/desaysv/ivi/vdb/event/VDEvent;)V

    return-void
.end method
