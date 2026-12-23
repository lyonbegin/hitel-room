import { Body, Controller, ForbiddenException, Get, HttpCode, Module, Param, Post, Req, UseGuards } from '@nestjs/common';
import { Type } from 'class-transformer';
import { IsInt, IsOptional, IsString, Length, Max, Min } from 'class-validator';
import { AuthModule } from '../auth/auth.module';
import { HttpJwtGuard } from '../auth/http-jwt.guard';
import { AuthClaims } from '../common/types';
import { RealtimeModule } from '../realtime/realtime.module';
import { RealtimeGateway } from '../realtime/realtime.gateway';
import { SessionService } from '../realtime/session.service';

const EMPTY_ROOM_MS = 10 * 60_000;

class CreatePublicRoomDto {
  @IsString() @Length(1, 100) title: string;
  @IsOptional() @Type(() => Number) @IsInt() @Min(2) @Max(8) maxParticipants?: number;
}

/** 누구나 목록에서 골라 들어가는 방. 방 상태와 권한은 기존 SessionService 를 그대로 쓴다. */
@UseGuards(HttpJwtGuard)
@Controller('public-rooms')
class PublicRoomsController {
  constructor(private readonly sessions: SessionService, private readonly gateway: RealtimeGateway) {}

  @Get()
  list() {
    for (const room of this.sessions.listOpen()) {
      this.sessions.pruneGuests(room.id);
      const people = [...room.participants.values()];
      const busy = people.some((p) => p.presence === 'LIVE' || p.presence === 'WAITING' || p.presence === 'READY');
      const last = Math.max(Date.parse(room.createdAt), ...people.map((p) => p.lastSeenAt ?? 0));
      if (!busy && Date.now() - last > EMPTY_ROOM_MS) {
        this.sessions.end(room.id, room.hostUserIds[0]);
        this.sessions.forget(room.id);
      }
    }
    return this.sessions.listOpen().map((s) => this.sessions.toPublic(s));
  }

  @Post()
  async create(@Body() dto: CreatePublicRoomDto, @Req() req: any) {
    const user = req.auth as AuthClaims;
    const mine = this.sessions.listOpen().filter((s) => s.hostUserIds.includes(user.sub));
    if (mine.length >= 5) throw new ForbiddenException('동시에 개설할 수 있는 방은 5개입니다.');
    const max = dto.maxParticipants ?? 4;
    const room = this.sessions.create({
      type: 'PUBLIC_ROOM',
      title: dto.title.trim() || '영상 대화방',
      hostUserIds: [user.sub],
      participants: [{
        userId: user.sub,
        displayName: user.name,
        role: 'HOST',
        permissions: {
          publishAudio: true, publishVideo: true, consumeAudio: true, consumeVideo: true,
          shareScreen: true, manageSession: true, manageParticipants: true,
        },
      }],
      policy: {
        topology: 'MANY_TO_MANY', maxParticipants: max, maxVideoPublishers: max, maxAudioPublishers: max,
        waitingRoom: false, requireHostStart: false, allowUnlistedParticipants: true, allowRejoinAfterEnd: false,
      },
    });
    return this.sessions.toPublic(await this.sessions.start(room.id, user.sub));
  }

  @Post(':id/end')
  @HttpCode(200)
  end(@Param('id') id: string, @Req() req: any) {
    const session = this.sessions.toPublic(this.sessions.end(id, (req.auth as AuthClaims).sub));
    this.gateway.server.to(`session:${id}`).emit('session:ended', { session });
    this.sessions.forget(id);
    return session;
  }
}

@Module({ imports: [AuthModule, RealtimeModule], controllers: [PublicRoomsController] })
export class PublicRoomsModule {}
